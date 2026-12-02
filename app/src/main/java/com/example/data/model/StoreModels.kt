package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToLong

@Keep
@IgnoreExtraProperties
data class StoreSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeName: String = "فروشگاه من",
    val currentUsdRateRial: Long = 3_000_000L,
    val previousUsdRateRial: Long = 3_000_000L,
    val roundingStepRial: Long = 1L,
    val nextProductCode: Long = 1L,
    val nextInvoiceNumber: Long = 1L,
    @ServerTimestamp val rateUpdatedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: Long = 1L,
    val name: String = "",
    val category: String = "عمومی",
    val usdValue: Double = 0.0,
    val initialPriceRial: Long = 0L,
    val initialRateRial: Long = 3_000_000L,
    val barcode: String = "",
    val stockQuantity: Long = 0L,
    val minStockThreshold: Long = 0L,
    val stockAlertEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun isOutOfStockAlertActive(): Boolean =
        stockAlertEnabled && stockQuantity <= 0L

    fun isLowStockAlertActive(): Boolean =
        stockAlertEnabled && stockQuantity > 0L && minStockThreshold > 0L && stockQuantity <= minStockThreshold

    fun hasAnyStockAlert(): Boolean =
        isOutOfStockAlertActive() || isLowStockAlertActive()
}

@Keep
@IgnoreExtraProperties
data class RateHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val oldRateRial: Long = 0L,
    val newRateRial: Long = 0L,
    val changePercent: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

enum class MovementType(val code: String, val labelFa: String) {
    IN("IN", "ورود کالا"),
    OUT("OUT", "خروج کالا"),
    ADJUST("ADJUST", "تنظیم موجودی");

    companion object {
        fun fromCode(raw: String): MovementType =
            entries.firstOrNull { it.code == raw } ?: IN
    }
}

@Keep
@IgnoreExtraProperties
data class StockMovement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productCode: Long = 1L,
    val productName: String = "",
    val movementType: String = MovementType.IN.code,
    val quantity: Long = 1L,
    val resultingStock: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun resolvedType(): MovementType = MovementType.fromCode(movementType)
}

enum class CheckType(val code: String, val labelFa: String) {
    PAYABLE("PAYABLE", "پرداختی (بدهی)"),
    RECEIVABLE("RECEIVABLE", "دریافتی (طلب)");

    companion object {
        fun fromCode(raw: String): CheckType =
            entries.firstOrNull { it.code == raw } ?: PAYABLE
    }
}

enum class CheckStatus(val code: String, val labelFa: String) {
    PENDING("PENDING", "در انتظار سررسید"),
    CLEARED("CLEARED", "پاس شده"),
    RETURNED("RETURNED", "برگشتی");

    companion object {
        fun fromCode(raw: String): CheckStatus =
            entries.firstOrNull { it.code == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class CheckEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val checkNumber: String = "",
    val checkType: String = CheckType.PAYABLE.code,
    val partyName: String = "",
    val bankName: String = "",
    val amountRial: Long = 0L,
    val dueDateEpochMillis: Long = 0L,
    val dueDateLabel: String = "",
    val status: String = CheckStatus.PENDING.code,
    val alertDaysBefore: Long = 2L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedType(): CheckType = CheckType.fromCode(checkType)
    fun resolvedStatus(): CheckStatus = CheckStatus.fromCode(status)

    fun daysUntilDue(nowMillis: Long = System.currentTimeMillis()): Long {
        return PersianDateUtils.daysBetweenLocalDates(nowMillis, dueDateEpochMillis)
    }

    fun isDueAlertActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (resolvedStatus() != CheckStatus.PENDING) return false
        val daysLeft = daysUntilDue(nowMillis)
        return daysLeft <= alertDaysBefore
    }

    fun dueCountdownLabel(nowMillis: Long = System.currentTimeMillis()): String {
        val statusEnum = resolvedStatus()
        if (statusEnum != CheckStatus.PENDING) return statusEnum.labelFa
        val daysLeft = daysUntilDue(nowMillis)
        return when {
            daysLeft < 0L -> "${PersianFormat.formatCode(abs(daysLeft))} روز گذشته از سررسید"
            daysLeft == 0L -> "سررسید امروز"
            daysLeft == 1L -> "سررسید فردا"
            else -> "${PersianFormat.formatCode(daysLeft)} روز تا سررسید"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class StoreReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val note: String = "",
    val remindAtEpochMillis: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun isDueNowOrToday(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (completed) return false
        val daysLeft = PersianDateUtils.daysBetweenLocalDates(nowMillis, remindAtEpochMillis)
        return daysLeft <= 0L
    }
}

enum class SalePaymentMethod(val code: String, val labelFa: String) {
    CASH("CASH", "نقدی"),
    CHECK("CHECK", "چکی");

    companion object {
        fun fromCode(raw: String): SalePaymentMethod =
            entries.firstOrNull { it.code == raw } ?: CASH
    }
}

@Keep
@IgnoreExtraProperties
data class SaleLineItem(
    val productId: String = "",
    val productCode: Long = 0L,
    val productName: String = "",
    val quantity: Long = 1L,
    val unitPriceRial: Long = 0L,
    val lineTotalRial: Long = 0L,
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "productCode" to productCode,
        "productName" to productName,
        "quantity" to quantity,
        "unitPriceRial" to unitPriceRial,
        "lineTotalRial" to lineTotalRial,
    )
}

@Keep
@IgnoreExtraProperties
data class SaleInvoice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val invoiceNumber: Long = 1L,
    val buyerName: String = "",
    val buyerPhone: String = "",
    val items: List<SaleLineItem> = emptyList(),
    val totalRial: Long = 0L,
    val paymentMethod: String = SalePaymentMethod.CASH.code,
    val linkedCheckId: String = "",
    val checkNumber: String = "",
    val checkBankName: String = "",
    val checkDueDateEpochMillis: Long = 0L,
    val checkDueDateLabel: String = "",
    val saleDateEpochMillis: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedPaymentMethod(): SalePaymentMethod = SalePaymentMethod.fromCode(paymentMethod)

    fun totalQuantity(): Long = items.sumOf { it.quantity.coerceAtLeast(0L) }

    fun matchesSearchQuery(rawQuery: String): Boolean {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return true
        val normalizedQuery = PricingCalculator.normalizeDigits(trimmed).removePrefix("#")
        val normalizedPhone = PricingCalculator.normalizeDigits(buyerPhone)
        val normalizedCheck = PricingCalculator.normalizeDigits(checkNumber)

        return buyerName.contains(trimmed, ignoreCase = true) ||
            buyerPhone.contains(trimmed, ignoreCase = true) ||
            (normalizedQuery.isNotEmpty() && normalizedPhone.contains(normalizedQuery, ignoreCase = true)) ||
            (normalizedQuery.isNotEmpty() && invoiceNumber.toString().contains(normalizedQuery)) ||
            (normalizedQuery.isNotEmpty() && normalizedCheck.contains(normalizedQuery, ignoreCase = true)) ||
            items.any { it.productName.contains(trimmed, ignoreCase = true) }
    }
}

enum class ProductSortOption(val labelFa: String) {
    CODE_ASC("کد (صعودی)"),
    CODE_DESC("کد (نزولی)"),
    PRICE_DESC("گران‌ترین"),
    PRICE_ASC("ارزان‌ترین"),
    NAME_ASC("نام (الفبا)"),
}

enum class BulkPriceUnit(val labelFa: String) {
    RIAL("ریال"),
    TOMAN("تومان"),
    USD("دلار ($)"),
}

data class BulkProductDraft(
    val name: String,
    val category: String,
    val usdValue: Double,
    val initialPriceRial: Long,
    val initialRateRial: Long,
)

object PricingCalculator {

    val supportedRoundingSteps: List<Pair<Long, String>> = listOf(
        1L to "دقیق (۱ ریال)",
        1_000L to "رند به ۱,۰۰۰ ریال",
        10_000L to "رند به ۱۰,۰۰۰ ریال",
        50_000L to "رند به ۵۰,۰۰۰ ریال",
        100_000L to "رند به ۱۰۰,۰۰۰ ریال",
    )

    fun computeRialPrice(
        usdValue: Double,
        currentUsdRateRial: Long,
        roundingStepRial: Long,
    ): Long {
        if (usdValue <= 0.0 || currentUsdRateRial <= 0L) return 0L
        val raw = usdValue * currentUsdRateRial.toDouble()
        val step = if (roundingStepRial in listOf(1L, 1_000L, 10_000L, 50_000L, 100_000L)) {
            roundingStepRial
        } else {
            1L
        }
        if (step <= 1L) return raw.roundToLong().coerceAtLeast(0L)
        return ((raw / step.toDouble()).roundToLong() * step).coerceAtLeast(0L)
    }

    fun computeUsdFromRial(priceRial: Long, rateRial: Long): Double {
        if (priceRial <= 0L || rateRial <= 0L) return 0.0
        return priceRial.toDouble() / rateRial.toDouble()
    }

    fun computeRateChangePercent(oldRateRial: Long, newRateRial: Long): Double {
        if (oldRateRial <= 0L) return 0.0
        return ((newRateRial - oldRateRial).toDouble() / oldRateRial.toDouble()) * 100.0
    }

    fun applyPercentToRate(baseRateRial: Long, percentDelta: Double): Long {
        if (baseRateRial <= 0L) return 1L
        val computed = (baseRateRial.toDouble() * (1.0 + percentDelta / 100.0)).roundToLong()
        return computed.coerceIn(1L, 1_000_000_000L)
    }

    fun parseBulkProductLines(
        rawText: String,
        currentUsdRateRial: Long,
        unit: BulkPriceUnit,
        defaultCategory: String = "عمومی",
    ): List<BulkProductDraft> {
        if (currentUsdRateRial <= 0L) return emptyList()
        val normalized = normalizeDigits(rawText)
        val results = mutableListOf<BulkProductDraft>()

        normalized.lines().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isBlank()) return@forEach

            val parts = line
                .split(Regex("\\s*[|\\t،;:]\\s*|\\s+[-–—]\\s+|\\s*(?:(?<!\\d),|,(?!\\d))\\s*"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            if (parts.size >= 2) {
                val name = parts[0].take(120)
                val priceToken = parts[1]
                    .replace(",", "")
                    .replace("_", "")
                    .replace("ریال", "")
                    .replace("تومان", "")
                    .replace("$", "")
                    .trim()
                val numericPrice = priceToken.toDoubleOrNull()
                val category = parts.getOrNull(2)?.take(60)?.ifBlank { defaultCategory } ?: defaultCategory

                if (name.isNotBlank() && numericPrice != null && numericPrice > 0.0) {
                    val draft = buildDraft(
                        name = name,
                        category = category,
                        numericPrice = numericPrice,
                        unit = unit,
                        currentUsdRateRial = currentUsdRateRial,
                    )
                    if (draft != null) results.add(draft)
                }
            } else {
                val match = Regex("^(.+?)\\s+([0-9]+(?:[.,_][0-9]+)*)$").find(line)
                if (match != null) {
                    val name = match.groupValues[1].trim().take(120)
                    val numericPrice = match.groupValues[2].replace(",", "").replace("_", "").toDoubleOrNull()
                    if (name.isNotBlank() && numericPrice != null && numericPrice > 0.0) {
                        val draft = buildDraft(
                            name = name,
                            category = defaultCategory,
                            numericPrice = numericPrice,
                            unit = unit,
                            currentUsdRateRial = currentUsdRateRial,
                        )
                        if (draft != null) results.add(draft)
                    }
                }
            }
        }
        return results
    }

    private fun buildDraft(
        name: String,
        category: String,
        numericPrice: Double,
        unit: BulkPriceUnit,
        currentUsdRateRial: Long,
    ): BulkProductDraft? {
        val (usdVal, rialVal) = when (unit) {
            BulkPriceUnit.RIAL -> {
                val rial = numericPrice.roundToLong().coerceAtLeast(1L)
                computeUsdFromRial(rial, currentUsdRateRial) to rial
            }
            BulkPriceUnit.TOMAN -> {
                val rial = (numericPrice * 10.0).roundToLong().coerceAtLeast(1L)
                computeUsdFromRial(rial, currentUsdRateRial) to rial
            }
            BulkPriceUnit.USD -> {
                val rial = (numericPrice * currentUsdRateRial.toDouble()).roundToLong().coerceAtLeast(1L)
                numericPrice to rial
            }
        }
        if (usdVal <= 0.0 || usdVal > 1_000_000_000.0) return null
        return BulkProductDraft(
            name = name,
            category = category.ifBlank { "عمومی" },
            usdValue = usdVal,
            initialPriceRial = rialVal,
            initialRateRial = currentUsdRateRial,
        )
    }

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                '٫' -> sb.append('.')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}

object PersianFormat {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private val intFormatter = DecimalFormat("#,###", DecimalFormatSymbols(Locale.US))
    private val usdFormatter = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))
    private val usdPreciseFormatter = DecimalFormat("#,##0.###", DecimalFormatSymbols(Locale.US))

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatCode(code: Long): String = toPersianDigits(code.toString())

    fun formatRial(amountRial: Long): String {
        return "${toPersianDigits(intFormatter.format(amountRial))} ریال"
    }

    fun formatRialNumberOnly(amountRial: Long): String {
        return toPersianDigits(intFormatter.format(amountRial))
    }

    fun formatToman(amountRial: Long): String {
        val toman = amountRial / 10L
        return "${toPersianDigits(intFormatter.format(toman))} تومان"
    }

    fun formatUsd(usdValue: Double): String {
        val formatted = if (usdValue < 1.0) {
            usdPreciseFormatter.format(usdValue)
        } else {
            usdFormatter.format(usdValue)
        }
        return "${toPersianDigits(formatted)} دلار"
    }

    fun formatPercentDelta(percent: Double): String {
        val sign = when {
            percent > 0.005 -> "+"
            percent < -0.005 -> "-"
            else -> ""
        }
        val formatted = usdFormatter.format(abs(percent))
        return "$sign${toPersianDigits(formatted)}٪"
    }
}

object PersianDateUtils {
    private val gDaysInMonth = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    private val persianMonths = arrayOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )

    fun gregorianToJalali(gyInput: Int, gmInput: Int, gdInput: Int): Triple<Int, Int, Int> {
        var gy = gyInput
        val gm = gmInput
        val gd = gdInput
        val gDayNoBase: Int
        var jDayNo: Int
        val jNp: Int
        var jy: Int

        gy -= 1600
        val gmZero = gm - 1
        val gdZero = gd - 1

        var gDayNo = 365 * gy + (gy + 3) / 4 - (gy + 99) / 100 + (gy + 399) / 400
        for (i in 0 until gmZero) {
            gDayNo += gDaysInMonth[i]
        }
        if (gmZero > 1 && ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0))) {
            gDayNo++
        }
        gDayNo += gdZero
        gDayNoBase = gDayNo

        jDayNo = gDayNoBase - 79
        jNp = jDayNo / 12053
        jDayNo %= 12053

        jy = 979 + 33 * jNp + 4 * (jDayNo / 1461)
        jDayNo %= 1461

        if (jDayNo >= 366) {
            jy += (jDayNo - 1) / 365
            jDayNo = (jDayNo - 1) % 365
        }

        val jDaysInMonth = intArrayOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, 30, 29)
        var i = 0
        while (i < 11 && jDayNo >= jDaysInMonth[i]) {
            jDayNo -= jDaysInMonth[i]
            i++
        }
        val jm = i + 1
        val jd = jDayNo + 1
        return Triple(jy, jm, jd)
    }

    fun toJalaliNumericDate(epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
        val (jy, jm, jd) = gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
        val raw = String.format(Locale.US, "%04d/%02d/%02d", jy, jm, jd)
        return PersianFormat.toPersianDigits(raw)
    }

    fun toJalaliFriendlyDate(epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
        val (jy, jm, jd) = gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
        val monthName = persianMonths.getOrElse(jm - 1) { "" }
        return PersianFormat.toPersianDigits("$jd $monthName $jy")
    }

    fun toJalaliDateTime(epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
        val timePart = String.format(
            Locale.US,
            "%02d:%02d",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
        )
        return "${toJalaliFriendlyDate(epochMillis, timeZone)} • ساعت ${PersianFormat.toPersianDigits(timePart)}"
    }

    fun utcDatePickerMillisToLocalEpoch(
        utcMidnightMillis: Long,
        hourOfDay: Int = 9,
        minute: Int = 0,
        localTimeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMidnightMillis
        }
        val localCal = Calendar.getInstance(localTimeZone).apply {
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, hourOfDay.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return localCal.timeInMillis
    }

    fun localEpochToUtcDatePickerMillis(
        localEpochMillis: Long,
        localTimeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val localCal = Calendar.getInstance(localTimeZone).apply {
            timeInMillis = localEpochMillis
        }
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.YEAR, localCal.get(Calendar.YEAR))
            set(Calendar.MONTH, localCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, localCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return utcCal.timeInMillis
    }

    fun addDaysAtHour(
        daysFromNow: Int,
        hourOfDay: Int = 9,
        minute: Int = 0,
        baseMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = baseMillis
            add(Calendar.DAY_OF_YEAR, daysFromNow)
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun daysBetweenLocalDates(
        fromEpochMillis: Long,
        toEpochMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val start = Calendar.getInstance(timeZone).apply {
            timeInMillis = fromEpochMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance(timeZone).apply {
            timeInMillis = toEpochMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return ((end - start).toDouble() / 86_400_000.0).roundToLong()
    }
}
