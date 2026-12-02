package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.BulkProductDraft
import com.example.data.model.CheckEntry
import com.example.data.model.CheckStatus
import com.example.data.model.CheckType
import com.example.data.model.MovementType
import com.example.data.model.PricingCalculator
import com.example.data.model.Product
import com.example.data.model.RateHistoryEntry
import com.example.data.model.SaleInvoice
import com.example.data.model.SaleLineItem
import com.example.data.model.SalePaymentMethod
import com.example.data.model.StockMovement
import com.example.data.model.StoreReminder
import com.example.data.model.StoreSettings
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("کاربر باید با حساب گوگل وارد شده باشد.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun storeDoc(uid: String) = userDoc(uid).collection("settings").document("store")
    private fun productsCol(uid: String) = userDoc(uid).collection("products")
    private fun rateHistoryCol(uid: String) = userDoc(uid).collection("rateHistory")
    private fun stockMovementsCol(uid: String) = userDoc(uid).collection("stockMovements")
    private fun checksCol(uid: String) = userDoc(uid).collection("checks")
    private fun remindersCol(uid: String) = userDoc(uid).collection("reminders")
    private fun salesCol(uid: String) = userDoc(uid).collection("sales")

    fun observeStoreSettings(userId: String): Flow<StoreSettings?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "عدم تطابق شناسه کاربر" }
        val docRef = storeDoc(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StoreSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, OperationType.GET, docRef.path, userId)
                    throw error
                }
        )
    }

    fun observeProducts(userId: String): Flow<List<Product>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "عدم تطابق شناسه کاربر" }
        val path = "users/$userId/products"
        emitAll(
            productsCol(userId)
                .orderBy("code", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Product::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeRateHistory(userId: String): Flow<List<RateHistoryEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "عدم تطابق شناسه کاربر" }
        val path = "users/$userId/rateHistory"
        emitAll(
            rateHistoryCol(userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RateHistoryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeStockMovements(userId: String): Flow<List<StockMovement>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "عدم تطابق شناسه کاربر" }
        val path = "users/$userId/stockMovements"
        emitAll(
            stockMovementsCol(userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StockMovement::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeChecks(userId: String): Flow<List<CheckEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "عدم تطابق شناسه کاربر" }
        val path = "users/$userId/checks"
        emitAll(
            checksCol(userId)
                .orderBy("dueDateEpochMillis", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CheckEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeReminders(userId: String): Flow<List<StoreReminder>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "عدم تطابق شناسه کاربر" }
        val path = "users/$userId/reminders"
        emitAll(
            remindersCol(userId)
                .orderBy("remindAtEpochMillis", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StoreReminder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeSales(userId: String): Flow<List<SaleInvoice>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "عدم تطابق شناسه کاربر" }
        val path = "users/$userId/sales"
        emitAll(
            salesCol(userId)
                .orderBy("invoiceNumber", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SaleInvoice::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfSignedIn(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    suspend fun ensureStoreInitialized(
        userId: String,
        defaultStoreName: String = "فروشگاه من",
        initialRateRial: Long = 3_000_000L,
    ): Result<Unit> {
        val path = "users/$userId/settings/store"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeRate = initialRateRial.coerceIn(1L, 1_000_000_000L)
            val safeName = defaultStoreName.trim().ifBlank { "فروشگاه من" }.take(80)
            val ref = storeDoc(uid)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) {
                    tx.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "storeName" to safeName,
                            "currentUsdRateRial" to safeRate,
                            "previousUsdRateRial" to safeRate,
                            "roundingStepRial" to 1L,
                            "nextProductCode" to 1L,
                            "rateUpdatedAt" to FieldValue.serverTimestamp(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addProduct(
        userId: String,
        name: String,
        category: String,
        usdValue: Double,
        initialPriceRial: Long,
        initialRateRial: Long,
        barcode: String = "",
        stockQuantity: Long = 0L,
        minStockThreshold: Long = 0L,
        stockAlertEnabled: Boolean = false,
    ): Result<Long> {
        val path = "users/$userId/products"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanName = name.trim().take(120)
            require(cleanName.isNotEmpty()) { "نام محصول نمی‌تواند خالی باشد." }
            val cleanCategory = category.trim().ifBlank { "عمومی" }.take(60)
            require(usdValue > 0.0 && usdValue <= 1_000_000_000.0) { "ارزش دلاری معتبر نیست." }
            val safeInitialPrice = initialPriceRial.coerceIn(0L, 1_000_000_000_000L)
            val safeInitialRate = initialRateRial.coerceIn(1L, 1_000_000_000L)
            val cleanBarcode = PricingCalculator.normalizeDigits(barcode).trim().take(64)
            val safeStock = stockQuantity.coerceIn(0L, 10_000_000L)
            val safeThreshold = minStockThreshold.coerceIn(0L, 10_000_000L)

            val storeRef = storeDoc(uid)
            val productRef = productsCol(uid).document()

            val assignedCode = db.runTransaction { tx ->
                val storeSnap = tx.get(storeRef)
                val nextCode = if (storeSnap.exists()) {
                    (storeSnap.getLong("nextProductCode") ?: 1L).coerceAtLeast(1L)
                } else {
                    1L
                }

                if (!storeSnap.exists()) {
                    tx.set(
                        storeRef,
                        mapOf(
                            "userId" to uid,
                            "storeName" to "فروشگاه من",
                            "currentUsdRateRial" to safeInitialRate,
                            "previousUsdRateRial" to safeInitialRate,
                            "roundingStepRial" to 1L,
                            "nextProductCode" to nextCode + 1L,
                            "rateUpdatedAt" to FieldValue.serverTimestamp(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    tx.update(
                        storeRef,
                        mapOf(
                            "nextProductCode" to nextCode + 1L,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                tx.set(
                    productRef,
                    mapOf(
                        "userId" to uid,
                        "code" to nextCode,
                        "name" to cleanName,
                        "category" to cleanCategory,
                        "usdValue" to usdValue,
                        "initialPriceRial" to safeInitialPrice,
                        "initialRateRial" to safeInitialRate,
                        "barcode" to cleanBarcode,
                        "stockQuantity" to safeStock,
                        "minStockThreshold" to safeThreshold,
                        "stockAlertEnabled" to stockAlertEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                nextCode
            }.await()

            Result.success(assignedCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun importProductsBulk(
        userId: String,
        items: List<BulkProductDraft>,
    ): Result<List<Long>> {
        val path = "users/$userId/products"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(items.isNotEmpty()) { "لیست محصولات خالی است." }

            val storeRef = storeDoc(uid)
            val allAssignedCodes = mutableListOf<Long>()

            for (chunk in items.chunked(40)) {
                val chunkCodes = db.runTransaction { tx ->
                    val storeSnap = tx.get(storeRef)
                    val startCode = if (storeSnap.exists()) {
                        (storeSnap.getLong("nextProductCode") ?: 1L).coerceAtLeast(1L)
                    } else {
                        1L
                    }
                    val fallbackRate = chunk.first().initialRateRial.coerceIn(1L, 1_000_000_000L)

                    if (!storeSnap.exists()) {
                        tx.set(
                            storeRef,
                            mapOf(
                                "userId" to uid,
                                "storeName" to "فروشگاه من",
                                "currentUsdRateRial" to fallbackRate,
                                "previousUsdRateRial" to fallbackRate,
                                "roundingStepRial" to 1L,
                                "nextProductCode" to startCode + chunk.size.toLong(),
                                "rateUpdatedAt" to FieldValue.serverTimestamp(),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    } else {
                        tx.update(
                            storeRef,
                            mapOf(
                                "nextProductCode" to startCode + chunk.size.toLong(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }

                    val codes = mutableListOf<Long>()
                    chunk.forEachIndexed { index, draft ->
                        val assignedCode = startCode + index.toLong()
                        val productRef = productsCol(uid).document()
                        tx.set(
                            productRef,
                            mapOf(
                                "userId" to uid,
                                "code" to assignedCode,
                                "name" to draft.name.trim().take(120),
                                "category" to draft.category.trim().ifBlank { "عمومی" }.take(60),
                                "usdValue" to draft.usdValue.coerceIn(0.000001, 1_000_000_000.0),
                                "initialPriceRial" to draft.initialPriceRial.coerceIn(0L, 1_000_000_000_000L),
                                "initialRateRial" to draft.initialRateRial.coerceIn(1L, 1_000_000_000L),
                                "barcode" to "",
                                "stockQuantity" to 0L,
                                "minStockThreshold" to 0L,
                                "stockAlertEnabled" to false,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                        codes.add(assignedCode)
                    }
                    codes.toList()
                }.await()
                allAssignedCodes.addAll(chunkCodes)
            }

            Result.success(allAssignedCodes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProduct(
        userId: String,
        productId: String,
        name: String,
        category: String,
        usdValue: Double,
        initialPriceRial: Long,
        initialRateRial: Long,
        barcode: String,
        stockQuantity: Long,
        minStockThreshold: Long,
        stockAlertEnabled: Boolean,
    ): Result<Unit> {
        val docPath = "users/$userId/products/$productId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(productId.isNotBlank())
            val cleanName = name.trim().take(120)
            require(cleanName.isNotEmpty()) { "نام محصول نمی‌تواند خالی باشد." }
            val cleanCategory = category.trim().ifBlank { "عمومی" }.take(60)
            require(usdValue > 0.0 && usdValue <= 1_000_000_000.0) { "ارزش دلاری معتبر نیست." }
            val cleanBarcode = PricingCalculator.normalizeDigits(barcode).trim().take(64)

            productsCol(uid).document(productId).update(
                mapOf(
                    "name" to cleanName,
                    "category" to cleanCategory,
                    "usdValue" to usdValue,
                    "initialPriceRial" to initialPriceRial.coerceIn(0L, 1_000_000_000_000L),
                    "initialRateRial" to initialRateRial.coerceIn(1L, 1_000_000_000L),
                    "barcode" to cleanBarcode,
                    "stockQuantity" to stockQuantity.coerceIn(0L, 10_000_000L),
                    "minStockThreshold" to minStockThreshold.coerceIn(0L, 10_000_000L),
                    "stockAlertEnabled" to stockAlertEnabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(userId: String, productId: String): Result<Unit> {
        val docPath = "users/$userId/products/$productId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(productId.isNotBlank())
            productsCol(uid).document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordStockMovement(
        userId: String,
        productId: String,
        movementType: MovementType,
        quantity: Long,
        note: String = "",
    ): Result<Long> {
        val path = "users/$userId/stockMovements"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(productId.isNotBlank())
            val safeQty = quantity.coerceIn(1L, 10_000_000L)
            val cleanNote = note.trim().take(120)

            val productRef = productsCol(uid).document(productId)
            val movementRef = stockMovementsCol(uid).document()

            val updatedStock = db.runTransaction { tx ->
                val productSnap = tx.get(productRef)
                require(productSnap.exists()) { "محصول یافت نشد." }
                val currentStock = (productSnap.getLong("stockQuantity") ?: 0L).coerceAtLeast(0L)
                val productCode = (productSnap.getLong("code") ?: 1L).coerceAtLeast(1L)
                val productName = (productSnap.getString("name") ?: "کالا").take(120)

                val newStock = when (movementType) {
                    MovementType.IN -> (currentStock + safeQty).coerceAtMost(10_000_000L)
                    MovementType.OUT -> {
                        if (currentStock < safeQty) {
                            throw IllegalStateException("موجودی فعلی ($currentStock عدد) برای خروج $safeQty عدد کافی نیست.")
                        }
                        currentStock - safeQty
                    }
                    MovementType.ADJUST -> safeQty
                }

                tx.update(
                    productRef,
                    mapOf(
                        "stockQuantity" to newStock,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                tx.set(
                    movementRef,
                    mapOf(
                        "userId" to uid,
                        "productId" to productId,
                        "productCode" to productCode,
                        "productName" to productName,
                        "movementType" to movementType.code,
                        "quantity" to safeQty,
                        "resultingStock" to newStock,
                        "note" to cleanNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                newStock
            }.await()

            Result.success(updatedStock)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStockMovement(userId: String, movementId: String): Result<Unit> {
        val docPath = "users/$userId/stockMovements/$movementId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(movementId.isNotBlank())
            stockMovementsCol(uid).document(movementId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addCheck(
        userId: String,
        checkNumber: String,
        checkType: CheckType,
        partyName: String,
        bankName: String,
        amountRial: Long,
        dueDateEpochMillis: Long,
        dueDateLabel: String,
        alertDaysBefore: Long,
        note: String,
    ): Result<String> {
        val path = "users/$userId/checks"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanNumber = PricingCalculator.normalizeDigits(checkNumber).trim().take(40)
            require(cleanNumber.isNotEmpty()) { "شماره چک نمی‌تواند خالی باشد." }
            val cleanParty = partyName.trim().take(80)
            require(cleanParty.isNotEmpty()) { "نام طرف حساب نمی‌تواند خالی باشد." }
            val cleanBank = bankName.trim().take(60)
            val safeAmount = amountRial.coerceIn(1L, 100_000_000_000L)
            val cleanDueLabel = dueDateLabel.trim().ifBlank { "سررسید ثبت‌شده" }.take(40)
            val safeAlertDays = alertDaysBefore.coerceIn(0L, 30L)
            val cleanNote = note.trim().take(120)

            val checkRef = checksCol(uid).document()
            checkRef.set(
                mapOf(
                    "userId" to uid,
                    "checkNumber" to cleanNumber,
                    "checkType" to checkType.code,
                    "partyName" to cleanParty,
                    "bankName" to cleanBank,
                    "amountRial" to safeAmount,
                    "dueDateEpochMillis" to dueDateEpochMillis.coerceAtLeast(0L),
                    "dueDateLabel" to cleanDueLabel,
                    "status" to CheckStatus.PENDING.code,
                    "alertDaysBefore" to safeAlertDays,
                    "note" to cleanNote,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(checkRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCheck(
        userId: String,
        checkId: String,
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
    ): Result<Unit> {
        val docPath = "users/$userId/checks/$checkId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(checkId.isNotBlank())
            val cleanNumber = PricingCalculator.normalizeDigits(checkNumber).trim().take(40)
            require(cleanNumber.isNotEmpty()) { "شماره چک نمی‌تواند خالی باشد." }
            val cleanParty = partyName.trim().take(80)
            require(cleanParty.isNotEmpty()) { "نام طرف حساب نمی‌تواند خالی باشد." }

            checksCol(uid).document(checkId).update(
                mapOf(
                    "checkNumber" to cleanNumber,
                    "checkType" to checkType.code,
                    "partyName" to cleanParty,
                    "bankName" to bankName.trim().take(60),
                    "amountRial" to amountRial.coerceIn(1L, 100_000_000_000L),
                    "dueDateEpochMillis" to dueDateEpochMillis.coerceAtLeast(0L),
                    "dueDateLabel" to dueDateLabel.trim().ifBlank { "سررسید ثبت‌شده" }.take(40),
                    "status" to status.code,
                    "alertDaysBefore" to alertDaysBefore.coerceIn(0L, 30L),
                    "note" to note.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCheckStatus(
        userId: String,
        checkId: String,
        status: CheckStatus,
    ): Result<Unit> {
        val docPath = "users/$userId/checks/$checkId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(checkId.isNotBlank())
            checksCol(uid).document(checkId).update(
                mapOf(
                    "status" to status.code,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCheck(userId: String, checkId: String): Result<Unit> {
        val docPath = "users/$userId/checks/$checkId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(checkId.isNotBlank())
            checksCol(uid).document(checkId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addReminder(
        userId: String,
        title: String,
        note: String,
        remindAtEpochMillis: Long,
    ): Result<String> {
        val path = "users/$userId/reminders"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "عنوان یادآور نمی‌تواند خالی باشد." }
            val cleanNote = note.trim().take(200)

            val reminderRef = remindersCol(uid).document()
            reminderRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "note" to cleanNote,
                    "remindAtEpochMillis" to remindAtEpochMillis.coerceAtLeast(0L),
                    "completed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(reminderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReminder(
        userId: String,
        reminderId: String,
        title: String,
        note: String,
        remindAtEpochMillis: Long,
        completed: Boolean,
    ): Result<Unit> {
        val docPath = "users/$userId/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(reminderId.isNotBlank())
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "عنوان یادآور نمی‌تواند خالی باشد." }

            remindersCol(uid).document(reminderId).update(
                mapOf(
                    "title" to cleanTitle,
                    "note" to note.trim().take(200),
                    "remindAtEpochMillis" to remindAtEpochMillis.coerceAtLeast(0L),
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleReminderCompleted(
        userId: String,
        reminderId: String,
        completed: Boolean,
    ): Result<Unit> {
        val docPath = "users/$userId/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(reminderId.isNotBlank())
            remindersCol(uid).document(reminderId).update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(userId: String, reminderId: String): Result<Unit> {
        val docPath = "users/$userId/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(reminderId.isNotBlank())
            remindersCol(uid).document(reminderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDailyUsdRate(
        userId: String,
        newRateRial: Long,
        note: String = "",
    ): Result<Unit> {
        val path = "users/$userId/settings/store"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeNewRate = newRateRial.coerceIn(1L, 1_000_000_000L)
            val cleanNote = note.trim().take(120)

            val storeRef = storeDoc(uid)
            val histRef = rateHistoryCol(uid).document()

            db.runTransaction { tx ->
                val storeSnap = tx.get(storeRef)
                val oldRate = if (storeSnap.exists()) {
                    (storeSnap.getLong("currentUsdRateRial") ?: safeNewRate).coerceIn(1L, 1_000_000_000L)
                } else {
                    safeNewRate
                }
                val changePercent = PricingCalculator.computeRateChangePercent(oldRate, safeNewRate)
                    .coerceIn(-99.9, 10_000.0)

                if (!storeSnap.exists()) {
                    tx.set(
                        storeRef,
                        mapOf(
                            "userId" to uid,
                            "storeName" to "فروشگاه من",
                            "currentUsdRateRial" to safeNewRate,
                            "previousUsdRateRial" to oldRate,
                            "roundingStepRial" to 1L,
                            "nextProductCode" to 1L,
                            "rateUpdatedAt" to FieldValue.serverTimestamp(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    tx.update(
                        storeRef,
                        mapOf(
                            "previousUsdRateRial" to oldRate,
                            "currentUsdRateRial" to safeNewRate,
                            "rateUpdatedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                tx.set(
                    histRef,
                    mapOf(
                        "userId" to uid,
                        "oldRateRial" to oldRate,
                        "newRateRial" to safeNewRate,
                        "changePercent" to changePercent,
                        "note" to cleanNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                null
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStorePreferences(
        userId: String,
        storeName: String,
        roundingStepRial: Long,
    ): Result<Unit> {
        val path = "users/$userId/settings/store"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeName = storeName.trim().ifBlank { "فروشگاه من" }.take(80)
            val safeStep = if (roundingStepRial in listOf(1L, 1_000L, 10_000L, 50_000L, 100_000L)) {
                roundingStepRial
            } else {
                1L
            }
            storeDoc(uid).update(
                mapOf(
                    "storeName" to safeName,
                    "roundingStepRial" to safeStep,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRateHistoryEntry(userId: String, historyId: String): Result<Unit> {
        val docPath = "users/$userId/rateHistory/$historyId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(historyId.isNotBlank())
            rateHistoryCol(uid).document(historyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createSale(
        userId: String,
        buyerName: String,
        buyerPhone: String,
        items: List<SaleLineItem>,
        paymentMethod: SalePaymentMethod,
        checkNumber: String = "",
        checkBankName: String = "",
        checkDueDateEpochMillis: Long = 0L,
        checkDueDateLabel: String = "",
        checkAlertDaysBefore: Long = 2L,
        saleDateEpochMillis: Long = System.currentTimeMillis(),
        note: String = "",
        deductStock: Boolean = true,
    ): Result<SaleInvoice> {
        val path = "users/$userId/sales"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanBuyer = buyerName.trim().take(100)
            require(cleanBuyer.isNotEmpty()) { "نام خریدار نمی‌تواند خالی باشد." }
            val cleanPhone = PricingCalculator.normalizeDigits(buyerPhone).trim().take(30)
            val cleanItems = items
                .filter { it.productName.isNotBlank() && it.quantity > 0L && it.unitPriceRial > 0L }
                .take(100)
                .map { item ->
                    val safeQty = item.quantity.coerceIn(1L, 10_000_000L)
                    val safeUnit = item.unitPriceRial.coerceIn(1L, 10_000_000_000L)
                    val safeTotal = (safeQty * safeUnit).coerceIn(1L, 100_000_000_000L)
                    item.copy(
                        productId = item.productId.take(128),
                        productCode = item.productCode.coerceAtLeast(0L),
                        productName = item.productName.trim().take(120),
                        quantity = safeQty,
                        unitPriceRial = safeUnit,
                        lineTotalRial = safeTotal,
                    )
                }
            require(cleanItems.isNotEmpty()) { "حداقل یک کالا باید در فاکتور ثبت شود." }

            val totalRial = cleanItems.sumOf { it.lineTotalRial }.coerceIn(1L, 100_000_000_000L)
            val cleanCheckNum = if (paymentMethod == SalePaymentMethod.CHECK) {
                PricingCalculator.normalizeDigits(checkNumber).trim().take(40).also {
                    require(it.isNotEmpty()) { "برای پرداخت چکی، شماره چک الزامی است." }
                }
            } else ""
            val cleanBank = if (paymentMethod == SalePaymentMethod.CHECK) checkBankName.trim().take(60) else ""
            val safeCheckDueMillis = if (paymentMethod == SalePaymentMethod.CHECK) checkDueDateEpochMillis.coerceAtLeast(0L) else 0L
            val cleanCheckDueLabel = if (paymentMethod == SalePaymentMethod.CHECK) {
                checkDueDateLabel.trim().ifBlank { "سررسید ثبت‌شده" }.take(40)
            } else ""
            val safeAlertDays = checkAlertDaysBefore.coerceIn(0L, 30L)
            val safeSaleDate = saleDateEpochMillis.coerceAtLeast(0L)
            val cleanNote = note.trim().take(200)

            val storeRef = storeDoc(uid)
            val saleRef = salesCol(uid).document()
            val checkRef = if (paymentMethod == SalePaymentMethod.CHECK) checksCol(uid).document() else null

            val productIdsToDeduct = if (deductStock) {
                cleanItems.mapNotNull { it.productId.takeIf(String::isNotBlank) }.distinct()
            } else {
                emptyList()
            }
            val productRefs = productIdsToDeduct.associateWith { pid -> productsCol(uid).document(pid) }

            val createdInvoice = db.runTransaction { tx ->
                // 1. All reads MUST occur before any writes
                val storeSnap = tx.get(storeRef)
                val productSnaps = productRefs.mapValues { (_, ref) -> tx.get(ref) }

                val invoiceNum = if (storeSnap.exists()) {
                    (storeSnap.getLong("nextInvoiceNumber") ?: 1L).coerceAtLeast(1L)
                } else {
                    1L
                }

                // 2. Store settings update / creation
                if (!storeSnap.exists()) {
                    tx.set(
                        storeRef,
                        mapOf(
                            "userId" to uid,
                            "storeName" to "فروشگاه من",
                            "currentUsdRateRial" to 3_000_000L,
                            "previousUsdRateRial" to 3_000_000L,
                            "roundingStepRial" to 1L,
                            "nextProductCode" to 1L,
                            "nextInvoiceNumber" to invoiceNum + 1L,
                            "rateUpdatedAt" to FieldValue.serverTimestamp(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    tx.update(
                        storeRef,
                        mapOf(
                            "nextInvoiceNumber" to invoiceNum + 1L,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                // 3. Optional inventory deduction for stocked items
                if (deductStock) {
                    val qtyByProductId = cleanItems
                        .filter { it.productId.isNotBlank() }
                        .groupBy { it.productId }
                        .mapValues { (_, list) -> list.sumOf { it.quantity } }

                    qtyByProductId.forEach { (pid, soldQty) ->
                        val pSnap = productSnaps[pid]
                        val pRef = productRefs[pid]
                        if (pSnap != null && pRef != null && pSnap.exists()) {
                            val currentStock = (pSnap.getLong("stockQuantity") ?: 0L).coerceAtLeast(0L)
                            if (currentStock > 0L && soldQty > 0L) {
                                val deductAmount = minOf(currentStock, soldQty)
                                val newStock = currentStock - deductAmount
                                val pCode = (pSnap.getLong("code") ?: 1L).coerceAtLeast(1L)
                                val pName = (pSnap.getString("name") ?: "کالا").take(120)

                                tx.update(
                                    pRef,
                                    mapOf(
                                        "stockQuantity" to newStock,
                                        "updatedAt" to FieldValue.serverTimestamp(),
                                    )
                                )
                                val mvRef = stockMovementsCol(uid).document()
                                tx.set(
                                    mvRef,
                                    mapOf(
                                        "userId" to uid,
                                        "productId" to pid,
                                        "productCode" to pCode,
                                        "productName" to pName,
                                        "movementType" to MovementType.OUT.code,
                                        "quantity" to deductAmount,
                                        "resultingStock" to newStock,
                                        "note" to "فروش فاکتور شماره $invoiceNum ($cleanBuyer)".take(120),
                                        "createdAt" to FieldValue.serverTimestamp(),
                                    )
                                )
                            }
                        }
                    }
                }

                // 4. Register linked receivable check when paying by check
                val linkedCheckId = if (checkRef != null) {
                    val checkNote = if (cleanNote.isNotBlank()) {
                        "فاکتور #$invoiceNum - $cleanNote"
                    } else {
                        "فاکتور فروش شماره $invoiceNum"
                    }.take(120)

                    tx.set(
                        checkRef,
                        mapOf(
                            "userId" to uid,
                            "checkNumber" to cleanCheckNum,
                            "checkType" to CheckType.RECEIVABLE.code,
                            "partyName" to cleanBuyer.take(80),
                            "bankName" to cleanBank,
                            "amountRial" to totalRial,
                            "dueDateEpochMillis" to safeCheckDueMillis,
                            "dueDateLabel" to cleanCheckDueLabel,
                            "status" to CheckStatus.PENDING.code,
                            "alertDaysBefore" to safeAlertDays,
                            "note" to checkNote,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    checkRef.id
                } else {
                    ""
                }

                // 5. Save the sale invoice document
                tx.set(
                    saleRef,
                    mapOf(
                        "userId" to uid,
                        "invoiceNumber" to invoiceNum,
                        "buyerName" to cleanBuyer,
                        "buyerPhone" to cleanPhone,
                        "items" to cleanItems.map { it.toMap() },
                        "totalRial" to totalRial,
                        "paymentMethod" to paymentMethod.code,
                        "linkedCheckId" to linkedCheckId,
                        "checkNumber" to cleanCheckNum,
                        "checkBankName" to cleanBank,
                        "checkDueDateEpochMillis" to safeCheckDueMillis,
                        "checkDueDateLabel" to cleanCheckDueLabel,
                        "saleDateEpochMillis" to safeSaleDate,
                        "note" to cleanNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                SaleInvoice(
                    id = saleRef.id,
                    userId = uid,
                    invoiceNumber = invoiceNum,
                    buyerName = cleanBuyer,
                    buyerPhone = cleanPhone,
                    items = cleanItems,
                    totalRial = totalRial,
                    paymentMethod = paymentMethod.code,
                    linkedCheckId = linkedCheckId,
                    checkNumber = cleanCheckNum,
                    checkBankName = cleanBank,
                    checkDueDateEpochMillis = safeCheckDueMillis,
                    checkDueDateLabel = cleanCheckDueLabel,
                    saleDateEpochMillis = safeSaleDate,
                    note = cleanNote,
                )
            }.await()

            Result.success(createdInvoice)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSale(
        userId: String,
        saleId: String,
        buyerName: String,
        buyerPhone: String,
        items: List<SaleLineItem>,
        paymentMethod: SalePaymentMethod,
        checkNumber: String = "",
        checkBankName: String = "",
        checkDueDateEpochMillis: Long = 0L,
        checkDueDateLabel: String = "",
        checkAlertDaysBefore: Long = 2L,
        saleDateEpochMillis: Long = System.currentTimeMillis(),
        note: String = "",
    ): Result<SaleInvoice> {
        val docPath = "users/$userId/sales/$saleId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(saleId.isNotBlank())
            val cleanBuyer = buyerName.trim().take(100)
            require(cleanBuyer.isNotEmpty()) { "نام خریدار نمی‌تواند خالی باشد." }
            val cleanPhone = PricingCalculator.normalizeDigits(buyerPhone).trim().take(30)
            val cleanItems = items
                .filter { it.productName.isNotBlank() && it.quantity > 0L && it.unitPriceRial > 0L }
                .take(100)
                .map { item ->
                    val safeQty = item.quantity.coerceIn(1L, 10_000_000L)
                    val safeUnit = item.unitPriceRial.coerceIn(1L, 10_000_000_000L)
                    val safeTotal = (safeQty * safeUnit).coerceIn(1L, 100_000_000_000L)
                    item.copy(
                        productId = item.productId.take(128),
                        productCode = item.productCode.coerceAtLeast(0L),
                        productName = item.productName.trim().take(120),
                        quantity = safeQty,
                        unitPriceRial = safeUnit,
                        lineTotalRial = safeTotal,
                    )
                }
            require(cleanItems.isNotEmpty()) { "حداقل یک کالا باید در فاکتور ثبت شود." }

            val totalRial = cleanItems.sumOf { it.lineTotalRial }.coerceIn(1L, 100_000_000_000L)
            val cleanCheckNum = if (paymentMethod == SalePaymentMethod.CHECK) {
                PricingCalculator.normalizeDigits(checkNumber).trim().take(40).also {
                    require(it.isNotEmpty()) { "برای پرداخت چکی، شماره چک الزامی است." }
                }
            } else ""
            val cleanBank = if (paymentMethod == SalePaymentMethod.CHECK) checkBankName.trim().take(60) else ""
            val safeCheckDueMillis = if (paymentMethod == SalePaymentMethod.CHECK) checkDueDateEpochMillis.coerceAtLeast(0L) else 0L
            val cleanCheckDueLabel = if (paymentMethod == SalePaymentMethod.CHECK) {
                checkDueDateLabel.trim().ifBlank { "سررسید ثبت‌شده" }.take(40)
            } else ""
            val safeAlertDays = checkAlertDaysBefore.coerceIn(0L, 30L)
            val safeSaleDate = saleDateEpochMillis.coerceAtLeast(0L)
            val cleanNote = note.trim().take(200)

            val saleRef = salesCol(uid).document(saleId)
            val newCheckRefIfNeeded = if (paymentMethod == SalePaymentMethod.CHECK) checksCol(uid).document() else null

            val updatedInvoice = db.runTransaction { tx ->
                // 1. Reads first
                val saleSnap = tx.get(saleRef)
                require(saleSnap.exists()) { "فاکتور فروش یافت نشد." }
                val existingInvoiceNumber = (saleSnap.getLong("invoiceNumber") ?: 1L).coerceAtLeast(1L)
                val existingLinkedCheckId = saleSnap.getString("linkedCheckId").orEmpty()
                val existingCheckRef = existingLinkedCheckId.takeIf(String::isNotBlank)?.let { checksCol(uid).document(it) }
                val existingCheckSnap = existingCheckRef?.let { tx.get(it) }

                // 2. Sync linked CheckEntry
                val checkNote = if (cleanNote.isNotBlank()) {
                    "فاکتور #$existingInvoiceNumber - $cleanNote"
                } else {
                    "فاکتور فروش شماره $existingInvoiceNumber"
                }.take(120)

                val finalLinkedCheckId = when (paymentMethod) {
                    SalePaymentMethod.CHECK -> {
                        if (existingCheckRef != null && existingCheckSnap != null && existingCheckSnap.exists()) {
                            val currentStatus = existingCheckSnap.getString("status") ?: CheckStatus.PENDING.code
                            tx.update(
                                existingCheckRef,
                                mapOf(
                                    "checkNumber" to cleanCheckNum,
                                    "checkType" to CheckType.RECEIVABLE.code,
                                    "partyName" to cleanBuyer.take(80),
                                    "bankName" to cleanBank,
                                    "amountRial" to totalRial,
                                    "dueDateEpochMillis" to safeCheckDueMillis,
                                    "dueDateLabel" to cleanCheckDueLabel,
                                    "status" to currentStatus,
                                    "alertDaysBefore" to safeAlertDays,
                                    "note" to checkNote,
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                )
                            )
                            existingCheckRef.id
                        } else {
                            val targetCheckRef = newCheckRefIfNeeded!!
                            tx.set(
                                targetCheckRef,
                                mapOf(
                                    "userId" to uid,
                                    "checkNumber" to cleanCheckNum,
                                    "checkType" to CheckType.RECEIVABLE.code,
                                    "partyName" to cleanBuyer.take(80),
                                    "bankName" to cleanBank,
                                    "amountRial" to totalRial,
                                    "dueDateEpochMillis" to safeCheckDueMillis,
                                    "dueDateLabel" to cleanCheckDueLabel,
                                    "status" to CheckStatus.PENDING.code,
                                    "alertDaysBefore" to safeAlertDays,
                                    "note" to checkNote,
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                )
                            )
                            targetCheckRef.id
                        }
                    }

                    SalePaymentMethod.CASH -> {
                        if (existingCheckRef != null && existingCheckSnap != null && existingCheckSnap.exists()) {
                            tx.delete(existingCheckRef)
                        }
                        ""
                    }
                }

                // 3. Update sale invoice document
                tx.update(
                    saleRef,
                    mapOf(
                        "buyerName" to cleanBuyer,
                        "buyerPhone" to cleanPhone,
                        "items" to cleanItems.map { it.toMap() },
                        "totalRial" to totalRial,
                        "paymentMethod" to paymentMethod.code,
                        "linkedCheckId" to finalLinkedCheckId,
                        "checkNumber" to cleanCheckNum,
                        "checkBankName" to cleanBank,
                        "checkDueDateEpochMillis" to safeCheckDueMillis,
                        "checkDueDateLabel" to cleanCheckDueLabel,
                        "saleDateEpochMillis" to safeSaleDate,
                        "note" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                SaleInvoice(
                    id = saleId,
                    userId = uid,
                    invoiceNumber = existingInvoiceNumber,
                    buyerName = cleanBuyer,
                    buyerPhone = cleanPhone,
                    items = cleanItems,
                    totalRial = totalRial,
                    paymentMethod = paymentMethod.code,
                    linkedCheckId = finalLinkedCheckId,
                    checkNumber = cleanCheckNum,
                    checkBankName = cleanBank,
                    checkDueDateEpochMillis = safeCheckDueMillis,
                    checkDueDateLabel = cleanCheckDueLabel,
                    saleDateEpochMillis = safeSaleDate,
                    note = cleanNote,
                )
            }.await()

            Result.success(updatedInvoice)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSale(
        userId: String,
        saleId: String,
        deleteLinkedCheck: Boolean = false,
    ): Result<String?> {
        val docPath = "users/$userId/sales/$saleId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(saleId.isNotBlank())
            val saleRef = salesCol(uid).document(saleId)

            val removedCheckId = db.runTransaction { tx ->
                val saleSnap = tx.get(saleRef)
                val linkedId = saleSnap.getString("linkedCheckId").orEmpty()
                val checkRef = if (deleteLinkedCheck && linkedId.isNotBlank()) {
                    checksCol(uid).document(linkedId)
                } else null
                val checkSnap = checkRef?.let { tx.get(it) }

                var deletedCheckId: String? = null
                if (checkRef != null && checkSnap != null && checkSnap.exists()) {
                    tx.delete(checkRef)
                    deletedCheckId = linkedId
                }
                if (saleSnap.exists()) {
                    tx.delete(saleRef)
                }
                deletedCheckId
            }.await()

            Result.success(removedCheckId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
