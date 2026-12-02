package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.model.CheckEntry
import com.example.data.model.CheckStatus
import com.example.data.model.PersianDateUtils
import com.example.data.model.PersianFormat
import com.example.data.model.Product
import com.example.data.model.StoreReminder
import java.util.concurrent.TimeUnit

object AlertNotificationManager {

    private const val CHANNEL_ID = "nerkhyar_alerts"
    private const val CHANNEL_NAME = "هشدارهای نرخ‌یار (چک، موجودی و یادآوری)"
    private const val PREFS_NAME = "nerkhyar_alert_prefs"

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "اعلان سررسید چک، اتمام موجودی کالا و یادآورهای روز خاص"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_store_alert)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun scheduleReminderAlert(context: Context, reminder: StoreReminder) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        val uniqueName = "reminder_${reminder.id}"
        if (reminder.id.isBlank() || reminder.completed) {
            workManager.cancelUniqueWork(uniqueName)
            return
        }

        val delayMillis = reminder.remindAtEpochMillis - System.currentTimeMillis()
        if (delayMillis > 0L) {
            val inputData = Data.Builder()
                .putInt(StoreAlertWorker.KEY_NOTIFICATION_ID, uniqueName.hashCode())
                .putString(StoreAlertWorker.KEY_TITLE, "یادآور: ${reminder.title}")
                .putString(
                    StoreAlertWorker.KEY_BODY,
                    reminder.note.ifBlank {
                        "زمان یادآوری (${PersianDateUtils.toJalaliDateTime(reminder.remindAtEpochMillis)}) فرا رسید."
                    },
                )
                .build()

            val request = OneTimeWorkRequestBuilder<StoreAlertWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(inputData)
                .build()

            workManager.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.REPLACE, request)
        } else {
            val dayKey = "rem_${reminder.id}_${PersianDateUtils.toJalaliNumericDate(System.currentTimeMillis())}"
            if (markNotifiedOnce(context, dayKey)) {
                showNotification(
                    context = context,
                    notificationId = uniqueName.hashCode(),
                    title = "یادآور امروز: ${reminder.title}",
                    body = reminder.note.ifBlank { "سررسید این یادآور فرا رسیده است." },
                )
            }
        }
    }

    fun scheduleCheckDueAlert(context: Context, check: CheckEntry) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        val uniqueName = "check_${check.id}"
        if (check.id.isBlank() || check.resolvedStatus() != CheckStatus.PENDING) {
            workManager.cancelUniqueWork(uniqueName)
            return
        }

        val leadMillis = check.alertDaysBefore * 86_400_000L
        val alertAtMillis = (check.dueDateEpochMillis - leadMillis).coerceAtLeast(0L)
        val delayMillis = alertAtMillis - System.currentTimeMillis()
        val typeLabel = check.resolvedType().labelFa
        val amountLabel = PersianFormat.formatRial(check.amountRial)

        if (delayMillis > 0L) {
            val inputData = Data.Builder()
                .putInt(StoreAlertWorker.KEY_NOTIFICATION_ID, uniqueName.hashCode())
                .putString(StoreAlertWorker.KEY_TITLE, "هشدار سررسید چک ${check.checkNumber}")
                .putString(
                    StoreAlertWorker.KEY_BODY,
                    "$typeLabel به نام ${check.partyName} • مبلغ $amountLabel • سررسید ${check.dueDateLabel}",
                )
                .build()

            val request = OneTimeWorkRequestBuilder<StoreAlertWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(inputData)
                .build()

            workManager.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.REPLACE, request)
        } else if (check.isDueAlertActive()) {
            val dayKey = "chk_${check.id}_${PersianDateUtils.toJalaliNumericDate(System.currentTimeMillis())}"
            if (markNotifiedOnce(context, dayKey)) {
                showNotification(
                    context = context,
                    notificationId = uniqueName.hashCode(),
                    title = "سررسید چک ${check.checkNumber} (${check.dueCountdownLabel()})",
                    body = "$typeLabel • ${check.partyName} • $amountLabel",
                )
            }
        }
    }

    fun notifyStockAlertsIfNeeded(context: Context, products: List<Product>) {
        if (!hasNotificationPermission(context)) return
        val alertProducts = products.filter { it.hasAnyStockAlert() }
        if (alertProducts.isEmpty()) return

        val todayTag = PersianDateUtils.toJalaliNumericDate(System.currentTimeMillis())
        alertProducts.forEach { product ->
            val key = "stk_${product.id}_${product.stockQuantity}_$todayTag"
            if (markNotifiedOnce(context, key)) {
                val title = if (product.isOutOfStockAlertActive()) {
                    "هشدار اتمام موجودی: ${product.name}"
                } else {
                    "هشدار کمبود موجودی: ${product.name}"
                }
                val body = if (product.isOutOfStockAlertActive()) {
                    "کد ${PersianFormat.formatCode(product.code)} ناموجود شده است (موجودی: ۰)."
                } else {
                    "کد ${PersianFormat.formatCode(product.code)} فقط ${PersianFormat.formatCode(product.stockQuantity)} عدد موجودی دارد."
                }
                showNotification(
                    context = context,
                    notificationId = ("stock_${product.id}").hashCode(),
                    title = title,
                    body = body,
                )
            }
        }
    }

    fun cancelReminderWork(context: Context, reminderId: String) {
        if (reminderId.isBlank()) return
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork("reminder_$reminderId")
    }

    fun cancelCheckWork(context: Context, checkId: String) {
        if (checkId.isBlank()) return
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork("check_$checkId")
    }

    private fun markNotifiedOnce(context: Context, key: String): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(key, false)) return false
        prefs.edit().putBoolean(key, true).apply()
        return true
    }
}

class StoreAlertWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getInt(KEY_NOTIFICATION_ID, System.currentTimeMillis().toInt())
        val title = inputData.getString(KEY_TITLE) ?: "هشدار نرخ‌یار"
        val body = inputData.getString(KEY_BODY) ?: "لطفاً برنامه را بررسی کنید."
        AlertNotificationManager.showNotification(applicationContext, id, title, body)
        return Result.success()
    }

    companion object {
        const val KEY_NOTIFICATION_ID = "notification_id"
        const val KEY_TITLE = "title"
        const val KEY_BODY = "body"
    }
}
