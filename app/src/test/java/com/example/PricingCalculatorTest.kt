package com.example

import com.example.data.model.BulkPriceUnit
import com.example.data.model.CheckEntry
import com.example.data.model.CheckStatus
import com.example.data.model.PersianDateUtils
import com.example.data.model.PricingCalculator
import com.example.data.model.Product
import com.example.data.model.SaleInvoice
import com.example.data.model.SaleLineItem
import com.example.data.model.SalePaymentMethod
import com.example.data.model.StoreReminder
import com.example.ui.theme.SeasonTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class PricingCalculatorTest {

    @Test
    fun proportionalThreePercentIncreaseMatchesUserExample() {
        val initialRate = 3_000_000L
        val initialProductPrice = 1_000_000L
        val usdValue = PricingCalculator.computeUsdFromRial(initialProductPrice, initialRate)

        val bumpedRate = PricingCalculator.applyPercentToRate(initialRate, 3.0)
        assertEquals(3_090_000L, bumpedRate)

        val updatedProductPrice = PricingCalculator.computeRialPrice(
            usdValue = usdValue,
            currentUsdRateRial = bumpedRate,
            roundingStepRial = 1L,
        )
        assertEquals(1_030_000L, updatedProductPrice)
    }

    @Test
    fun bulkParserSupportsPersianDigitsAndMultipleSeparators() {
        val raw = """
            کفش اسپرت - ۱۰۰۰۰۰۰
            پیراهن نخی، 850000، پوشاک
            کیف چرم : 2,400,000
        """.trimIndent()

        val parsed = PricingCalculator.parseBulkProductLines(
            rawText = raw,
            currentUsdRateRial = 3_000_000L,
            unit = BulkPriceUnit.RIAL,
        )
        assertEquals(3, parsed.size)
        assertEquals("کفش اسپرت", parsed[0].name)
        assertEquals(1_000_000L, parsed[0].initialPriceRial)
        assertEquals("پوشاک", parsed[1].category)
        assertEquals(2_400_000L, parsed[2].initialPriceRial)
    }

    @Test
    fun productStockAlertsTriggerOnlyWhenEnabledAndAtOrBelowThreshold() {
        val outProduct = Product(stockQuantity = 0L, minStockThreshold = 3L, stockAlertEnabled = true)
        assertTrue(outProduct.isOutOfStockAlertActive())
        assertFalse(outProduct.isLowStockAlertActive())
        assertTrue(outProduct.hasAnyStockAlert())

        val lowProduct = Product(stockQuantity = 2L, minStockThreshold = 3L, stockAlertEnabled = true)
        assertFalse(lowProduct.isOutOfStockAlertActive())
        assertTrue(lowProduct.isLowStockAlertActive())
        assertTrue(lowProduct.hasAnyStockAlert())

        val healthyProduct = Product(stockQuantity = 10L, minStockThreshold = 3L, stockAlertEnabled = true)
        assertFalse(healthyProduct.hasAnyStockAlert())

        val disabledAlertProduct = Product(stockQuantity = 0L, minStockThreshold = 3L, stockAlertEnabled = false)
        assertFalse(disabledAlertProduct.hasAnyStockAlert())
    }

    @Test
    fun checkDueAlertsAndJalaliConversionWorkAccurately() {
        val tz = TimeZone.getTimeZone("Asia/Tehran")
        // 2026-03-21 is 1405/01/01 (Nowruz 1405)
        assertEquals(Triple(1405, 1, 1), PersianDateUtils.gregorianToJalali(2026, 3, 21))

        val now = PersianDateUtils.addDaysAtHour(daysFromNow = 0, hourOfDay = 10, baseMillis = 1_780_000_000_000L, timeZone = tz)
        val inTwoDays = PersianDateUtils.addDaysAtHour(daysFromNow = 2, hourOfDay = 9, baseMillis = 1_780_000_000_000L, timeZone = tz)
        val inTenDays = PersianDateUtils.addDaysAtHour(daysFromNow = 10, hourOfDay = 9, baseMillis = 1_780_000_000_000L, timeZone = tz)

        val urgentCheck = CheckEntry(
            checkNumber = "1001",
            dueDateEpochMillis = inTwoDays,
            alertDaysBefore = 2L,
            status = CheckStatus.PENDING.code,
        )
        assertTrue(urgentCheck.isDueAlertActive(now))

        val clearedCheck = urgentCheck.copy(status = CheckStatus.CLEARED.code)
        assertFalse(clearedCheck.isDueAlertActive(now))

        val farCheck = urgentCheck.copy(dueDateEpochMillis = inTenDays)
        assertFalse(farCheck.isDueAlertActive(now))

        val dueReminder = StoreReminder(title = "تسویه", remindAtEpochMillis = now, completed = false)
        assertTrue(dueReminder.isDueNowOrToday(now))
        assertFalse(dueReminder.copy(completed = true).isDueNowOrToday(now))
    }

    @Test
    fun seasonThemeCyclesThroughAllFourSeasons() {
        assertEquals(SeasonTheme.SUMMER, SeasonTheme.SPRING.next())
        assertEquals(SeasonTheme.AUTUMN, SeasonTheme.SUMMER.next())
        assertEquals(SeasonTheme.WINTER, SeasonTheme.AUTUMN.next())
        assertEquals(SeasonTheme.SPRING, SeasonTheme.WINTER.next())
        assertEquals(SeasonTheme.AUTUMN, SeasonTheme.fromKey("autumn"))
        assertEquals(SeasonTheme.SPRING, SeasonTheme.fromKey("unknown"))
    }

    @Test
    fun saleInvoiceSearchMatchesBuyerNamePhoneInvoiceNumberAndItems() {
        val sale = SaleInvoice(
            invoiceNumber = 14L,
            buyerName = "علی رضایی",
            buyerPhone = "09123456789",
            items = listOf(
                SaleLineItem(
                    productCode = 2L,
                    productName = "کفش ورزشی",
                    quantity = 2L,
                    unitPriceRial = 1_500_000L,
                    lineTotalRial = 3_000_000L,
                )
            ),
            totalRial = 3_000_000L,
            paymentMethod = SalePaymentMethod.CHECK.code,
            checkNumber = "445566",
        )

        assertEquals(SalePaymentMethod.CHECK, sale.resolvedPaymentMethod())
        assertEquals(2L, sale.totalQuantity())
        assertTrue(sale.matchesSearchQuery("علی"))
        assertTrue(sale.matchesSearchQuery("رضایی"))
        assertTrue(sale.matchesSearchQuery("۰۹۱۲۳۴۵"))
        assertTrue(sale.matchesSearchQuery("#۱۴"))
        assertTrue(sale.matchesSearchQuery("4455"))
        assertTrue(sale.matchesSearchQuery("کفش"))
        assertFalse(sale.matchesSearchQuery("محمدی"))
    }
}
