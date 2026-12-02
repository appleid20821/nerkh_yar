package com.example.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.PersianDateUtils
import com.example.data.model.PersianFormat
import com.example.data.model.SaleInvoice
import com.example.data.model.SalePaymentMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object InvoicePdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 32f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2f) // 531f

    fun suggestedFileName(sale: SaleInvoice): String {
        return "Nerkhyar_Factor_${sale.invoiceNumber}.pdf"
    }

    suspend fun savePdfToDownloads(
        context: Context,
        storeName: String,
        sale: SaleInvoice,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                throw IllegalStateException("SAF_REQUIRED")
            }
            val fileName = "Nerkhyar_Factor_${sale.invoiceNumber}_${System.currentTimeMillis() % 100_000}.pdf"
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Nerkhyar")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("امکان ایجاد فایل PDF در پوشه Downloads وجود ندارد.")

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    renderInvoicePdf(context, storeName, sale, out)
                } ?: throw IllegalStateException("خطا در باز کردن خروجی فایل PDF")

                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } catch (t: Throwable) {
                resolver.delete(uri, null, null)
                throw t
            }
        }
    }

    suspend fun writePdfToUri(
        context: Context,
        storeName: String,
        sale: SaleInvoice,
        targetUri: Uri,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                renderInvoicePdf(context, storeName, sale, out)
            } ?: throw IllegalStateException("دسترسی نوشتن در فایل انتخابی ممکن نیست.")
            Unit
        }
    }

    suspend fun createShareablePdfUri(
        context: Context,
        storeName: String,
        sale: SaleInvoice,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
            val file = File(dir, suggestedFileName(sale))
            FileOutputStream(file).use { out ->
                renderInvoicePdf(context, storeName, sale, out)
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
        }
    }

    private fun renderInvoicePdf(
        context: Context,
        storeName: String,
        sale: SaleInvoice,
        outputStream: OutputStream,
    ) {
        val baseTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.vazirmatn)
        }.getOrNull() ?: Typeface.DEFAULT
        val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 18f
            color = Color.WHITE
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseTypeface
            textSize = 10.5f
            color = Color.parseColor("#E2F5E9")
        }
        val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 11.5f
            color = Color.parseColor("#0F172A")
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseTypeface
            textSize = 10f
            color = Color.parseColor("#1E293B")
        }
        val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 10f
            color = Color.parseColor("#0F172A")
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseTypeface
            textSize = 9f
            color = Color.parseColor("#64748B")
        }
        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14532D")
        }
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
        }
        val totalBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ECFDF5")
        }
        val tableHeaderBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
        }
        val altRowBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val accentBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#15803D")
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }

        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        val safeStoreName = storeName.ifBlank { "فروشگاه من" }
        val saleDateStr = PersianDateUtils.toJalaliDateTime(
            sale.saleDateEpochMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
        )

        // Header banner
        val headerRect = RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 72f)
        canvas.drawRoundRect(headerRect, 12f, 12f, headerBgPaint)
        drawRtlLayout(
            canvas = canvas,
            text = safeStoreName,
            left = MARGIN + 16f,
            top = MARGIN + 12f,
            width = CONTENT_WIDTH - 180f,
            paint = titlePaint,
            alignment = Layout.Alignment.ALIGN_NORMAL,
        )
        drawRtlLayout(
            canvas = canvas,
            text = "فاکتور فروش کالا",
            left = MARGIN + 16f,
            top = MARGIN + 40f,
            width = CONTENT_WIDTH - 180f,
            paint = subtitlePaint,
            alignment = Layout.Alignment.ALIGN_NORMAL,
        )
        drawRtlLayout(
            canvas = canvas,
            text = "شماره فاکتور: ${PersianFormat.formatCode(sale.invoiceNumber)}",
            left = MARGIN + 14f,
            top = MARGIN + 14f,
            width = 160f,
            paint = subtitlePaint,
            alignment = Layout.Alignment.ALIGN_OPPOSITE,
        )
        drawRtlLayout(
            canvas = canvas,
            text = saleDateStr,
            left = MARGIN + 14f,
            top = MARGIN + 38f,
            width = 200f,
            paint = subtitlePaint,
            alignment = Layout.Alignment.ALIGN_OPPOSITE,
        )

        var cursorY = MARGIN + 86f

        // Buyer details card
        val buyerCardHeight = if (sale.resolvedPaymentMethod() == SalePaymentMethod.CHECK) 76f else 56f
        val buyerRect = RectF(MARGIN, cursorY, PAGE_WIDTH - MARGIN, cursorY + buyerCardHeight)
        canvas.drawRoundRect(buyerRect, 10f, 10f, cardBgPaint)
        canvas.drawRoundRect(buyerRect, 10f, 10f, borderPaint)

        val phoneText = if (sale.buyerPhone.isNotBlank()) {
            PersianFormat.toPersianDigits(sale.buyerPhone)
        } else {
            "ثبت نشده"
        }
        drawRtlLayout(
            canvas = canvas,
            text = "خریدار: ${sale.buyerName}    |    شماره تماس: $phoneText",
            left = MARGIN + 14f,
            top = cursorY + 10f,
            width = CONTENT_WIDTH - 28f,
            paint = sectionTitlePaint,
        )

        val paymentSummary = if (sale.resolvedPaymentMethod() == SalePaymentMethod.CHECK) {
            val bankPart = if (sale.checkBankName.isNotBlank()) "بانک ${sale.checkBankName} • " else ""
            "نحوه تسویه: چکی (ثبت‌شده در دفتر چک) — شماره چک: ${PersianFormat.toPersianDigits(sale.checkNumber)} • ${bankPart}سررسید: ${sale.checkDueDateLabel}"
        } else {
            "نحوه تسویه: نقدی (ذخیره به نام خریدار)"
        }
        drawRtlLayout(
            canvas = canvas,
            text = paymentSummary,
            left = MARGIN + 14f,
            top = cursorY + 32f,
            width = CONTENT_WIDTH - 28f,
            paint = bodyPaint,
        )

        cursorY += buyerCardHeight + 14f

        // Table columns (from right to left across CONTENT_WIDTH = 531f)
        // Left edges:
        // Total (105): [32 .. 137]
        // Unit (95):   [137 .. 232]
        // Qty (46):    [232 .. 278]
        // Name (203):  [278 .. 481]
        // Code (46):   [481 .. 527]
        // Index (36):  [527 .. 563]
        fun drawTableHeader(y: Float): Float {
            val h = 28f
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + h)
            canvas.drawRect(rect, tableHeaderBgPaint)
            canvas.drawRect(rect, borderPaint)
            val textY = y + 6f
            drawRtlLayout(canvas, "ردیف", 527f, textY, 36f, boldBodyPaint, Layout.Alignment.ALIGN_CENTER)
            drawRtlLayout(canvas, "کد", 481f, textY, 46f, boldBodyPaint, Layout.Alignment.ALIGN_CENTER)
            drawRtlLayout(canvas, "شرح کالا", 282f, textY, 195f, boldBodyPaint, Layout.Alignment.ALIGN_NORMAL)
            drawRtlLayout(canvas, "تعداد", 232f, textY, 46f, boldBodyPaint, Layout.Alignment.ALIGN_CENTER)
            drawRtlLayout(canvas, "فی (ریال)", 141f, textY, 87f, boldBodyPaint, Layout.Alignment.ALIGN_CENTER)
            drawRtlLayout(canvas, "جمع کل (ریال)", 36f, textY, 97f, boldBodyPaint, Layout.Alignment.ALIGN_CENTER)
            return y + h
        }

        cursorY = drawTableHeader(cursorY)

        sale.items.forEachIndexed { index, item ->
            val nameLayout = createRtlLayout(item.productName, 195, bodyPaint, Layout.Alignment.ALIGN_NORMAL)
            val rowHeight = maxOf(26f, nameLayout.height + 12f)

            if (cursorY + rowHeight > PAGE_HEIGHT - 120f) {
                drawPageFooter(canvas, pageNumber, mutedPaint)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                cursorY = MARGIN
                drawRtlLayout(
                    canvas = canvas,
                    text = "ادامه فاکتور شماره ${PersianFormat.formatCode(sale.invoiceNumber)} — ${sale.buyerName}",
                    left = MARGIN,
                    top = cursorY,
                    width = CONTENT_WIDTH,
                    paint = sectionTitlePaint,
                )
                cursorY += 24f
                cursorY = drawTableHeader(cursorY)
            }

            val rowRect = RectF(MARGIN, cursorY, PAGE_WIDTH - MARGIN, cursorY + rowHeight)
            if (index % 2 == 1) {
                canvas.drawRect(rowRect, altRowBgPaint)
            }
            canvas.drawRect(rowRect, borderPaint)

            val textY = cursorY + 6f
            drawRtlLayout(
                canvas,
                PersianFormat.formatCode((index + 1).toLong()),
                527f,
                textY,
                36f,
                bodyPaint,
                Layout.Alignment.ALIGN_CENTER,
            )
            val codeLabel = if (item.productCode > 0L) PersianFormat.formatCode(item.productCode) else "—"
            drawRtlLayout(canvas, codeLabel, 481f, textY, 46f, bodyPaint, Layout.Alignment.ALIGN_CENTER)
            canvas.save()
            canvas.translate(282f, textY)
            nameLayout.draw(canvas)
            canvas.restore()
            drawRtlLayout(
                canvas,
                PersianFormat.formatCode(item.quantity),
                232f,
                textY,
                46f,
                bodyPaint,
                Layout.Alignment.ALIGN_CENTER,
            )
            drawRtlLayout(
                canvas,
                PersianFormat.formatRialNumberOnly(item.unitPriceRial),
                141f,
                textY,
                87f,
                bodyPaint,
                Layout.Alignment.ALIGN_CENTER,
            )
            drawRtlLayout(
                canvas,
                PersianFormat.formatRialNumberOnly(item.lineTotalRial),
                36f,
                textY,
                97f,
                boldBodyPaint,
                Layout.Alignment.ALIGN_CENTER,
            )

            cursorY += rowHeight
        }

        cursorY += 16f
        val footerBlockHeight = if (sale.note.isNotBlank()) 120f else 84f
        if (cursorY + footerBlockHeight > PAGE_HEIGHT - 44f) {
            drawPageFooter(canvas, pageNumber, mutedPaint)
            document.finishPage(page)
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            cursorY = MARGIN
        }

        // Totals card
        val totalsRect = RectF(MARGIN, cursorY, PAGE_WIDTH - MARGIN, cursorY + 64f)
        canvas.drawRoundRect(totalsRect, 10f, 10f, totalBgPaint)
        canvas.drawRoundRect(totalsRect, 10f, 10f, accentBorderPaint)

        drawRtlLayout(
            canvas = canvas,
            text = "جمع کل قابل پرداخت: ${PersianFormat.formatRial(sale.totalRial)}",
            left = MARGIN + 14f,
            top = cursorY + 11f,
            width = CONTENT_WIDTH - 28f,
            paint = sectionTitlePaint,
        )
        drawRtlLayout(
            canvas = canvas,
            text = "معادل: ${PersianFormat.formatToman(sale.totalRial)}   •   تعداد کل اقلام: ${PersianFormat.formatCode(sale.totalQuantity())} عدد",
            left = MARGIN + 14f,
            top = cursorY + 35f,
            width = CONTENT_WIDTH - 28f,
            paint = bodyPaint,
        )
        cursorY += 76f

        if (sale.note.isNotBlank()) {
            drawRtlLayout(
                canvas = canvas,
                text = "توضیحات فاکتور: ${sale.note}",
                left = MARGIN + 4f,
                top = cursorY,
                width = CONTENT_WIDTH - 8f,
                paint = bodyPaint,
            )
        }

        drawPageFooter(canvas, pageNumber, mutedPaint)
        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }

    private fun drawPageFooter(canvas: Canvas, pageNumber: Int, paint: TextPaint) {
        val footerY = PAGE_HEIGHT - 28f
        drawRtlLayout(
            canvas = canvas,
            text = "صادرشده با نرم‌افزار نرخ‌یار • گروه نرم‌افزاری Core Tech (۰۹۱۲۳۵۷۲۱۸۸)",
            left = MARGIN + 90f,
            top = footerY,
            width = CONTENT_WIDTH - 90f,
            paint = paint,
            alignment = Layout.Alignment.ALIGN_NORMAL,
        )
        drawRtlLayout(
            canvas = canvas,
            text = "صفحه ${PersianFormat.formatCode(pageNumber.toLong())}",
            left = MARGIN,
            top = footerY,
            width = 90f,
            paint = paint,
            alignment = Layout.Alignment.ALIGN_OPPOSITE,
        )
    }

    private fun createRtlLayout(
        text: String,
        widthPx: Int,
        paint: TextPaint,
        alignment: Layout.Alignment,
    ): StaticLayout {
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(1))
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(2f, 1.0f)
            .setIncludePad(false)
            .build()
    }

    private fun drawRtlLayout(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        width: Float,
        paint: TextPaint,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
    ) {
        val layout = createRtlLayout(text, width.toInt(), paint, alignment)
        canvas.save()
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
    }
}
