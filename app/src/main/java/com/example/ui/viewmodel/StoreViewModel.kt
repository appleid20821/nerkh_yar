package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BulkPriceUnit
import com.example.data.model.CheckEntry
import com.example.data.model.CheckStatus
import com.example.data.model.CheckType
import com.example.data.model.MovementType
import com.example.data.model.PersianFormat
import com.example.data.model.PricingCalculator
import com.example.data.model.Product
import com.example.data.model.ProductSortOption
import com.example.data.model.RateHistoryEntry
import com.example.data.model.SaleInvoice
import com.example.data.model.SaleLineItem
import com.example.data.model.SalePaymentMethod
import com.example.data.model.StockMovement
import com.example.data.model.StoreReminder
import com.example.data.model.StoreSettings
import com.example.data.remote.StoreRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class StoreDashboardData(
    val settings: StoreSettings,
    val allProducts: List<Product>,
    val filteredProducts: List<Product>,
    val categories: List<String>,
    val rateHistory: List<RateHistoryEntry>,
    val stockMovements: List<StockMovement>,
    val checks: List<CheckEntry>,
    val reminders: List<StoreReminder>,
    val allSales: List<SaleInvoice>,
    val filteredSales: List<SaleInvoice>,
    val outOfStockProducts: List<Product>,
    val lowStockProducts: List<Product>,
    val dueAlertChecks: List<CheckEntry>,
    val dueReminders: List<StoreReminder>,
    val searchQuery: String,
    val selectedCategory: String?,
    val sortOption: ProductSortOption,
    val salesSearchQuery: String,
    val salesPaymentFilter: SalePaymentMethod?,
) {
    val totalActiveAlertsCount: Int
        get() = outOfStockProducts.size + lowStockProducts.size + dueAlertChecks.size + dueReminders.size
}

class StoreViewModel(
    private val repository: StoreRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _sortOption = MutableStateFlow(ProductSortOption.CODE_ASC)
    val sortOption: StateFlow<ProductSortOption> = _sortOption.asStateFlow()

    private val _salesSearchQuery = MutableStateFlow("")
    private val _salesPaymentFilter = MutableStateFlow<SalePaymentMethod?>(null)

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val events = _events.asSharedFlow()

    private var initAttempted = false

    val dashboardState: StateFlow<UiState<StoreDashboardData>> = combine(
        repository.observeStoreSettings(currentUserId),
        repository.observeProducts(currentUserId),
        repository.observeRateHistory(currentUserId),
        repository.observeStockMovements(currentUserId),
        repository.observeChecks(currentUserId),
        repository.observeReminders(currentUserId),
        repository.observeSales(currentUserId),
        _searchQuery,
        _selectedCategory,
        _sortOption,
        _salesSearchQuery,
        _salesPaymentFilter,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val settings = values[0] as StoreSettings?
        @Suppress("UNCHECKED_CAST")
        val products = values[1] as List<Product>
        @Suppress("UNCHECKED_CAST")
        val history = values[2] as List<RateHistoryEntry>
        @Suppress("UNCHECKED_CAST")
        val movements = values[3] as List<StockMovement>
        @Suppress("UNCHECKED_CAST")
        val checks = values[4] as List<CheckEntry>
        @Suppress("UNCHECKED_CAST")
        val reminders = values[5] as List<StoreReminder>
        @Suppress("UNCHECKED_CAST")
        val sales = values[6] as List<SaleInvoice>
        val query = values[7] as String
        val category = values[8] as String?
        val sort = values[9] as ProductSortOption
        val salesQuery = values[10] as String
        val salesFilter = values[11] as SalePaymentMethod?

        if (settings == null && !initAttempted) {
            initAttempted = true
            viewModelScope.launch {
                repository.ensureStoreInitialized(currentUserId)
            }
        }

        val resolvedSettings = settings ?: StoreSettings(userId = currentUserId)
        val categories = products
            .map { it.category.ifBlank { "عمومی" } }
            .distinct()
            .sorted()

        val normalizedQuery = PricingCalculator.normalizeDigits(query).trim().removePrefix("#")
        val filtered = products
            .filter { product ->
                val matchesCategory = category == null || product.category == category
                val matchesQuery = if (normalizedQuery.isBlank()) {
                    true
                } else {
                    product.name.contains(query.trim(), ignoreCase = true) ||
                        product.code.toString() == normalizedQuery ||
                        product.code.toString().contains(normalizedQuery) ||
                        (product.barcode.isNotBlank() && product.barcode.contains(normalizedQuery, ignoreCase = true)) ||
                        product.category.contains(query.trim(), ignoreCase = true)
                }
                matchesCategory && matchesQuery
            }
            .let { list ->
                when (sort) {
                    ProductSortOption.CODE_ASC -> list.sortedBy { it.code }
                    ProductSortOption.CODE_DESC -> list.sortedByDescending { it.code }
                    ProductSortOption.PRICE_DESC -> list.sortedByDescending { it.usdValue }
                    ProductSortOption.PRICE_ASC -> list.sortedBy { it.usdValue }
                    ProductSortOption.NAME_ASC -> list.sortedBy { it.name }
                }
            }

        val filteredSales = sales.filter { sale ->
            val matchesMethod = salesFilter == null || sale.resolvedPaymentMethod() == salesFilter
            matchesMethod && sale.matchesSearchQuery(salesQuery)
        }

        val now = System.currentTimeMillis()
        val outOfStock = products.filter { it.isOutOfStockAlertActive() }
        val lowStock = products.filter { it.isLowStockAlertActive() }
        val dueChecks = checks.filter { it.isDueAlertActive(now) }
        val dueReminders = reminders.filter { it.isDueNowOrToday(now) }

        UiState.Success(
            StoreDashboardData(
                settings = resolvedSettings,
                allProducts = products,
                filteredProducts = filtered,
                categories = categories,
                rateHistory = history,
                stockMovements = movements,
                checks = checks,
                reminders = reminders,
                allSales = sales,
                filteredSales = filteredSales,
                outOfStockProducts = outOfStock,
                lowStockProducts = lowStock,
                dueAlertChecks = dueChecks,
                dueReminders = dueReminders,
                searchQuery = query,
                selectedCategory = category,
                sortOption = sort,
                salesSearchQuery = salesQuery,
                salesPaymentFilter = salesFilter,
            )
        ) as UiState<StoreDashboardData>
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing store dashboard", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "خطا در دریافت اطلاعات فروشگاه"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelected(category: String?) {
        _selectedCategory.value = category
    }

    fun onSortOptionSelected(option: ProductSortOption) {
        _sortOption.value = option
    }

    fun onSalesSearchQueryChange(query: String) {
        _salesSearchQuery.value = query
    }

    fun onSalesPaymentFilterSelected(method: SalePaymentMethod?) {
        _salesPaymentFilter.value = method
    }

    fun addSingleProduct(
        name: String,
        category: String,
        priceInput: String,
        isUsdInput: Boolean,
        currentUsdRateRial: Long,
        barcode: String = "",
        stockQuantity: Long = 0L,
        minStockThreshold: Long = 0L,
        stockAlertEnabled: Boolean = false,
        onSuccess: (Long) -> Unit = {},
    ) {
        val normalized = PricingCalculator.normalizeDigits(priceInput)
            .replace(",", "")
            .replace("_", "")
            .trim()
        val numericVal = normalized.toDoubleOrNull()
        if (name.trim().isEmpty()) {
            _events.tryEmit("لطفاً نام محصول را وارد کنید.")
            return
        }
        if (numericVal == null || numericVal <= 0.0) {
            _events.tryEmit("لطفاً قیمت معتبر وارد کنید.")
            return
        }
        val safeRate = currentUsdRateRial.coerceAtLeast(1L)
        val (usdVal, initialRial) = if (isUsdInput) {
            numericVal to (numericVal * safeRate.toDouble()).toLong().coerceAtLeast(1L)
        } else {
            val rial = numericVal.toLong().coerceAtLeast(1L)
            PricingCalculator.computeUsdFromRial(rial, safeRate) to rial
        }

        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.addProduct(
                userId = currentUserId,
                name = name,
                category = category,
                usdValue = usdVal,
                initialPriceRial = initialRial,
                initialRateRial = safeRate,
                barcode = barcode,
                stockQuantity = stockQuantity,
                minStockThreshold = minStockThreshold,
                stockAlertEnabled = stockAlertEnabled,
            )
            _isMutating.value = false
            result.onSuccess { assignedCode ->
                _events.tryEmit("محصول «${name.trim()}» با کد ${PersianFormat.formatCode(assignedCode)} ثبت شد.")
                onSuccess(assignedCode)
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "خطا در ثبت محصول")
            }
        }
    }

    fun updateExistingProduct(
        productId: String,
        name: String,
        category: String,
        priceInput: String,
        isUsdInput: Boolean,
        currentUsdRateRial: Long,
        barcode: String = "",
        stockQuantity: Long = 0L,
        minStockThreshold: Long = 0L,
        stockAlertEnabled: Boolean = false,
        onSuccess: () -> Unit = {},
    ) {
        val normalized = PricingCalculator.normalizeDigits(priceInput)
            .replace(",", "")
            .replace("_", "")
            .trim()
        val numericVal = normalized.toDoubleOrNull()
        if (name.trim().isEmpty()) {
            _events.tryEmit("لطفاً نام محصول را وارد کنید.")
            return
        }
        if (numericVal == null || numericVal <= 0.0) {
            _events.tryEmit("لطفاً قیمت معتبر وارد کنید.")
            return
        }
        val safeRate = currentUsdRateRial.coerceAtLeast(1L)
        val (usdVal, initialRial) = if (isUsdInput) {
            numericVal to (numericVal * safeRate.toDouble()).toLong().coerceAtLeast(1L)
        } else {
            val rial = numericVal.toLong().coerceAtLeast(1L)
            PricingCalculator.computeUsdFromRial(rial, safeRate) to rial
        }

        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateProduct(
                userId = currentUserId,
                productId = productId,
                name = name,
                category = category,
                usdValue = usdVal,
                initialPriceRial = initialRial,
                initialRateRial = safeRate,
                barcode = barcode,
                stockQuantity = stockQuantity,
                minStockThreshold = minStockThreshold,
                stockAlertEnabled = stockAlertEnabled,
            )
            _isMutating.value = false
            result.onSuccess {
                _events.tryEmit("مشخصات و موجودی محصول به‌روزرسانی شد.")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "خطا در ویرایش محصول")
            }
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteProduct(currentUserId, product.id)
            _isMutating.value = false
            result.onSuccess {
                _events.tryEmit("محصول کد ${PersianFormat.formatCode(product.code)} حذف شد.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "خطا در حذف محصول")
            }
        }
    }

    fun recordStockMovement(
        product: Product,
        movementType: MovementType,
        quantity: Long,
        note: String,
        onSuccess: (Long) -> Unit = {},
    ) {
        if (quantity <= 0L) {
            _events.tryEmit("تعداد باید بیشتر از صفر باشد.")
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.recordStockMovement(
                userId = currentUserId,
                productId = product.id,
                movementType = movementType,
                quantity = quantity,
                note = note,
            )
            _isMutating.value = false
            result.onSuccess { newStock ->
                val stockMsg = "${movementType.labelFa} ثبت شد • موجودی جدید: ${PersianFormat.formatCode(newStock)} عدد"
                if (product.stockAlertEnabled && newStock <= 0L) {
                    _events.tryEmit("هشدار: موجودی «${product.name}» به صفر رسید!")
                } else {
                    _events.tryEmit(stockMsg)
                }
                onSuccess(newStock)
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "خطا در ثبت ورود/خروج کالا")
            }
        }
    }

    fun deleteStockMovement(movementId: String) {
        viewModelScope.launch {
            repository.deleteStockMovement(currentUserId, movementId)
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "خطا در حذف سابقه انبار")
                }
        }
    }

    fun saveCheck(
        editingCheckId: String?,
        checkNumber: String,
        checkType: CheckType,
        partyName: String,
        bankName: String,
        amountRial: Long,
        dueDateEpochMillis: Long,
        dueDateLabel: String,
        status: CheckStatus,
        alertDaysBefore: Long,
        note: String,
        onSaved: (String) -> Unit = {},
    ) {
        if (checkNumber.trim().isEmpty()) {
            _events.tryEmit("شماره چک را وارد کنید.")
            return
        }
        if (partyName.trim().isEmpty()) {
            _events.tryEmit("نام طرف حساب را وارد کنید.")
            return
        }
        if (amountRial <= 0L) {
            _events.tryEmit("مبلغ چک باید معتبر باشد.")
            return
        }

        viewModelScope.launch {
            _isMutating.value = true
            if (editingCheckId == null) {
                val res = repository.addCheck(
                    userId = currentUserId,
                    checkNumber = checkNumber,
                    checkType = checkType,
                    partyName = partyName,
                    bankName = bankName,
                    amountRial = amountRial,
                    dueDateEpochMillis = dueDateEpochMillis,
                    dueDateLabel = dueDateLabel,
                    alertDaysBefore = alertDaysBefore,
                    note = note,
                )
                _isMutating.value = false
                res.onSuccess { id ->
                    _events.tryEmit("چک شماره $checkNumber ثبت شد.")
                    onSaved(id)
                }.onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "خطا در ثبت چک")
                }
            } else {
                val res = repository.updateCheck(
                    userId = currentUserId,
                    checkId = editingCheckId,
                    checkNumber = checkNumber,
                    checkType = checkType,
                    partyName = partyName,
                    bankName = bankName,
                    amountRial = amountRial,
                    dueDateEpochMillis = dueDateEpochMillis,
                    dueDateLabel = dueDateLabel,
                    status = status,
                    alertDaysBefore = alertDaysBefore,
                    note = note,
                )
                _isMutating.value = false
                res.onSuccess {
                    _events.tryEmit("اطلاعات چک به‌روزرسانی شد.")
                    onSaved(editingCheckId)
                }.onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "خطا در ویرایش چک")
                }
            }
        }
    }

    fun updateCheckStatus(check: CheckEntry, status: CheckStatus) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.updateCheckStatus(currentUserId, check.id, status)
            _isMutating.value = false
            res.onSuccess {
                _events.tryEmit("وضعیت چک به «${status.labelFa}» تغییر یافت.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "خطا در تغییر وضعیت چک")
            }
        }
    }

    fun deleteCheck(check: CheckEntry, onDeleted: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.deleteCheck(currentUserId, check.id)
            _isMutating.value = false
            res.onSuccess {
                _events.tryEmit("چک شماره ${check.checkNumber} حذف شد.")
                onDeleted(check.id)
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "خطا در حذف چک")
            }
        }
    }

    fun saveReminder(
        editingReminderId: String?,
        title: String,
        note: String,
        remindAtEpochMillis: Long,
        completed: Boolean,
        onSaved: (String) -> Unit = {},
    ) {
        if (title.trim().isEmpty()) {
            _events.tryEmit("عنوان یادآور را وارد کنید.")
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            if (editingReminderId == null) {
                val res = repository.addReminder(
                    userId = currentUserId,
                    title = title,
                    note = note,
                    remindAtEpochMillis = remindAtEpochMillis,
                )
                _isMutating.value = false
                res.onSuccess { id ->
                    _events.tryEmit("یادآور «${title.trim()}» ثبت شد.")
                    onSaved(id)
                }.onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "خطا در ثبت یادآور")
                }
            } else {
                val res = repository.updateReminder(
                    userId = currentUserId,
                    reminderId = editingReminderId,
                    title = title,
                    note = note,
                    remindAtEpochMillis = remindAtEpochMillis,
                    completed = completed,
                )
                _isMutating.value = false
                res.onSuccess {
                    _events.tryEmit("یادآور به‌روزرسانی شد.")
                    onSaved(editingReminderId)
                }.onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "خطا در ویرایش یادآور")
                }
            }
        }
    }

    fun toggleReminderCompleted(reminder: StoreReminder) {
        viewModelScope.launch {
            val res = repository.toggleReminderCompleted(
                userId = currentUserId,
                reminderId = reminder.id,
                completed = !reminder.completed,
            )
            res.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "خطا در تغییر وضعیت یادآور")
            }
        }
    }

    fun deleteReminder(reminder: StoreReminder, onDeleted: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.deleteReminder(currentUserId, reminder.id)
            _isMutating.value = false
            res.onSuccess {
                _events.tryEmit("یادآور حذف شد.")
                onDeleted(reminder.id)
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "خطا در حذف یادآور")
            }
        }
    }

    fun importBulkProducts(
        rawText: String,
        unit: BulkPriceUnit,
        defaultCategory: String,
        currentUsdRateRial: Long,
        onSuccess: (List<Long>) -> Unit = {},
    ) {
        val drafts = PricingCalculator.parseBulkProductLines(
            rawText = rawText,
            currentUsdRateRial = currentUsdRateRial,
            unit = unit,
            defaultCategory = defaultCategory,
        )
        if (drafts.isEmpty()) {
            _events.tryEmit("هیچ ردیف معتبری پیدا نشد. مثال: کفش اسپرت - 1000000")
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.importProductsBulk(currentUserId, drafts)
            _isMutating.value = false
            result.onSuccess { codes ->
                val first = PersianFormat.formatCode(codes.first())
                val last = PersianFormat.formatCode(codes.last())
                _events.tryEmit(
                    "${PersianFormat.formatCode(codes.size.toLong())} محصول با کدهای $first تا $last ثبت شد."
                )
                onSuccess(codes)
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "خطا در ثبت گروهی محصولات")
            }
        }
    }

    fun applyNewUsdRate(
        newRateRial: Long,
        note: String = "",
        onSuccess: () -> Unit = {},
    ) {
        if (newRateRial <= 0L || newRateRial > 1_000_000_000L) {
            _events.tryEmit("نرخ دلار باید بین ۱ تا ۱,۰۰۰,۰۰۰,۰۰۰ ریال باشد.")
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateDailyUsdRate(currentUserId, newRateRial, note)
            _isMutating.value = false
            result.onSuccess {
                _events.tryEmit("نرخ دلار به ${PersianFormat.formatRial(newRateRial)} تغییر یافت و همه قیمت‌ها به‌روز شدند.")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "خطا در به‌روزرسانی نرخ دلار")
            }
        }
    }

    fun applyPercentChangeToUsdRate(
        currentRateRial: Long,
        percentDelta: Double,
        onSuccess: () -> Unit = {},
    ) {
        if (percentDelta <= -99.0 || percentDelta > 5000.0) {
            _events.tryEmit("درصد تغییر معتبر نیست.")
            return
        }
        val newRate = PricingCalculator.applyPercentToRate(currentRateRial, percentDelta)
        val note = "تغییر ${PersianFormat.formatPercentDelta(percentDelta)} نرخ دلار"
        applyNewUsdRate(newRate, note, onSuccess)
    }

    fun updateStorePreferences(
        storeName: String,
        roundingStepRial: Long,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateStorePreferences(currentUserId, storeName, roundingStepRial)
            _isMutating.value = false
            result.onSuccess {
                _events.tryEmit("تنظیمات فروشگاه ذخیره شد.")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "خطا در ذخیره تنظیمات")
            }
        }
    }

    fun deleteHistoryEntry(historyId: String) {
        viewModelScope.launch {
            repository.deleteRateHistoryEntry(currentUserId, historyId)
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "خطا در حذف سابقه")
                }
        }
    }

    fun saveSale(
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
        onSaved: (SaleInvoice) -> Unit = {},
    ) {
        if (buyerName.trim().isEmpty()) {
            _events.tryEmit("نام خریدار را وارد کنید.")
            return
        }
        if (items.isEmpty()) {
            _events.tryEmit("حداقل یک کالا به فاکتور اضافه کنید.")
            return
        }
        if (paymentMethod == SalePaymentMethod.CHECK && checkNumber.trim().isEmpty()) {
            _events.tryEmit("برای پرداخت چکی، شماره چک را وارد کنید.")
            return
        }

        viewModelScope.launch {
            _isMutating.value = true
            val result = if (editingSaleId == null) {
                repository.createSale(
                    userId = currentUserId,
                    buyerName = buyerName,
                    buyerPhone = buyerPhone,
                    items = items,
                    paymentMethod = paymentMethod,
                    checkNumber = checkNumber,
                    checkBankName = checkBankName,
                    checkDueDateEpochMillis = checkDueDateEpochMillis,
                    checkDueDateLabel = checkDueDateLabel,
                    checkAlertDaysBefore = checkAlertDaysBefore,
                    saleDateEpochMillis = saleDateEpochMillis,
                    note = note,
                    deductStock = deductStock,
                )
            } else {
                repository.updateSale(
                    userId = currentUserId,
                    saleId = editingSaleId,
                    buyerName = buyerName,
                    buyerPhone = buyerPhone,
                    items = items,
                    paymentMethod = paymentMethod,
                    checkNumber = checkNumber,
                    checkBankName = checkBankName,
                    checkDueDateEpochMillis = checkDueDateEpochMillis,
                    checkDueDateLabel = checkDueDateLabel,
                    checkAlertDaysBefore = checkAlertDaysBefore,
                    saleDateEpochMillis = saleDateEpochMillis,
                    note = note,
                )
            }
            _isMutating.value = false

            result.onSuccess { saved ->
                val msg = if (editingSaleId == null) {
                    val checkSuffix = if (paymentMethod == SalePaymentMethod.CHECK) " و چک دریافتی ثبت شد" else ""
                    "فاکتور شماره ${PersianFormat.formatCode(saved.invoiceNumber)} برای «${saved.buyerName}» صادر$checkSuffix."
                } else {
                    "فاکتور شماره ${PersianFormat.formatCode(saved.invoiceNumber)} ویرایش و ذخیره شد."
                }
                _events.tryEmit(msg)
                onSaved(saved)
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "خطا در ثبت فاکتور فروش")
            }
        }
    }

    fun deleteSale(
        sale: SaleInvoice,
        deleteLinkedCheck: Boolean = false,
        onDeletedCheckId: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.deleteSale(
                userId = currentUserId,
                saleId = sale.id,
                deleteLinkedCheck = deleteLinkedCheck,
            )
            _isMutating.value = false
            res.onSuccess { deletedCheckId ->
                if (!deletedCheckId.isNullOrBlank()) {
                    onDeletedCheckId(deletedCheckId)
                }
                _events.tryEmit("فاکتور شماره ${PersianFormat.formatCode(sale.invoiceNumber)} حذف شد.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "خطا در حذف فاکتور")
            }
        }
    }

    private companion object {
        const val TAG = "StoreVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
