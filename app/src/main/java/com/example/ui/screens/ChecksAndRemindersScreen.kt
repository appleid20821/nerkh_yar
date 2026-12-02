package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.CheckEntry
import com.example.data.model.CheckStatus
import com.example.data.model.CheckType
import com.example.data.model.PersianDateUtils
import com.example.data.model.PersianFormat
import com.example.data.model.PricingCalculator
import com.example.data.model.StoreReminder
import com.example.ui.theme.RateDownColor
import com.example.ui.theme.RateUpColor
import com.example.ui.viewmodel.StoreDashboardData
import java.util.Calendar
import java.util.Locale

private enum class ChecksRemindersSection(val labelFa: String) {
    CHECKS("دفتر چک‌ها و سررسید"),
    REMINDERS("یادآوری روز خاص"),
}

@Composable
fun ChecksAndRemindersScreen(
    data: StoreDashboardData,
    isSaving: Boolean,
    onSaveCheck: (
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
    ) -> Unit,
    onUpdateCheckStatus: (CheckEntry, CheckStatus) -> Unit,
    onDeleteCheck: (CheckEntry) -> Unit,
    onSaveReminder: (
        editingReminderId: String?,
        title: String,
        note: String,
        remindAtEpochMillis: Long,
        completed: Boolean,
    ) -> Unit,
    onToggleReminderCompleted: (StoreReminder) -> Unit,
    onDeleteReminder: (StoreReminder) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeSection by remember { mutableStateOf(ChecksRemindersSection.CHECKS) }
    var statusFilter by remember { mutableStateOf<CheckStatus?>(null) }

    var showCheckSheet by remember { mutableStateOf(false) }
    var editingCheck by remember { mutableStateOf<CheckEntry?>(null) }

    var showReminderSheet by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<StoreReminder?>(null) }

    val pendingPayableSum = remember(data.checks) {
        data.checks
            .filter { it.resolvedStatus() == CheckStatus.PENDING && it.resolvedType() == CheckType.PAYABLE }
            .sumOf { it.amountRial }
    }
    val pendingReceivableSum = remember(data.checks) {
        data.checks
            .filter { it.resolvedStatus() == CheckStatus.PENDING && it.resolvedType() == CheckType.RECEIVABLE }
            .sumOf { it.amountRial }
    }

    val filteredChecks = remember(data.checks, statusFilter) {
        if (statusFilter == null) data.checks
        else data.checks.filter { it.resolvedStatus() == statusFilter }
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
            item(key = "section_switcher") {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checks_reminders_section_toggle"),
                ) {
                    ChecksRemindersSection.entries.forEachIndexed { index, sec ->
                        val count = if (sec == ChecksRemindersSection.CHECKS) data.dueAlertChecks.size
                        else data.dueReminders.size
                        val label = if (count > 0) "${sec.labelFa} (${PersianFormat.formatCode(count.toLong())})"
                        else sec.labelFa
                        SegmentedButton(
                            selected = activeSection == sec,
                            onClick = { activeSection = sec },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ChecksRemindersSection.entries.size,
                            ),
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            if (activeSection == ChecksRemindersSection.CHECKS) {
                // Summary Row
                item(key = "checks_summary") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "چک‌های پرداختی در انتظار",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Text(
                                    text = PersianFormat.formatRial(pendingPayableSum),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "چک‌های دریافتی در انتظار",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = PersianFormat.formatRial(pendingReceivableSum),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }

                // Due Checks Alert Banner
                if (data.dueAlertChecks.isNotEmpty()) {
                    item(key = "due_checks_banner") {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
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
                                        text = "هشدار سررسید چک (${PersianFormat.formatCode(data.dueAlertChecks.size.toLong())} مورد)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                                data.dueAlertChecks.take(3).forEach { chk ->
                                    Text(
                                        text = "• چک ${chk.checkNumber} (${chk.partyName}) — ${chk.dueCountdownLabel()} — ${PersianFormat.formatRial(chk.amountRial)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }
                    }
                }

                // Add Button + Filter Chips
                item(key = "checks_controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                editingCheck = null
                                showCheckSheet = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("add_check_button"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ثبت چک جدید", fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = statusFilter == null,
                                onClick = { statusFilter = null },
                                label = { Text("همه (${PersianFormat.formatCode(data.checks.size.toLong())})") },
                            )
                            CheckStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = statusFilter == st,
                                    onClick = { statusFilter = if (statusFilter == st) null else st },
                                    label = { Text(st.labelFa) },
                                )
                            }
                        }
                    }
                }

                if (filteredChecks.isEmpty()) {
                    item(key = "empty_checks") {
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
                                    imageVector = Icons.Filled.Payments,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    text = "چکی ثبت نشده است",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "چک‌های پرداختی و دریافتی را ثبت کنید تا برنامه پیش از سررسید به شما هشدار دهد.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = filteredChecks,
                        key = { it.id },
                    ) { check ->
                        CheckItemCard(
                            check = check,
                            onEdit = {
                                editingCheck = check
                                showCheckSheet = true
                            },
                            onMarkCleared = { onUpdateCheckStatus(check, CheckStatus.CLEARED) },
                            onMarkReturned = { onUpdateCheckStatus(check, CheckStatus.RETURNED) },
                            onMarkPending = { onUpdateCheckStatus(check, CheckStatus.PENDING) },
                            onDelete = { onDeleteCheck(check) },
                        )
                    }
                }
            } else {
                // REMINDERS SECTION
                item(key = "reminders_header") {
                    Button(
                        onClick = {
                            editingReminder = null
                            showReminderSheet = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("add_reminder_button"),
                    ) {
                        Icon(Icons.Filled.Alarm, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ثبت یادآور برای روز خاص", fontWeight = FontWeight.Bold)
                    }
                }

                if (data.dueReminders.isNotEmpty()) {
                    item(key = "due_reminders_banner") {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                    Text(
                                        text = "یادآورهای امروز و سررسید شده (${PersianFormat.formatCode(data.dueReminders.size.toLong())})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                                data.dueReminders.take(3).forEach { rem ->
                                    Text(
                                        text = "• ${rem.title} (${PersianDateUtils.toJalaliDateTime(rem.remindAtEpochMillis)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }
                    }
                }

                if (data.reminders.isEmpty()) {
                    item(key = "empty_reminders") {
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
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    text = "یادآوری ثبت نشده است",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "برای تسویه حساب، سفارش بار، انبارگردانی یا تاریخ خاص یادآور تنظیم کنید تا در زمان مشخص اعلان دریافت کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = data.reminders,
                        key = { it.id },
                    ) { reminder ->
                        ReminderItemCard(
                            reminder = reminder,
                            onToggleComplete = { onToggleReminderCompleted(reminder) },
                            onEdit = {
                                editingReminder = reminder
                                showReminderSheet = true
                            },
                            onDelete = { onDeleteReminder(reminder) },
                        )
                    }
                }
            }
        }
    }

    if (showCheckSheet) {
        CheckEditorSheet(
            editingCheck = editingCheck,
            isSaving = isSaving,
            onDismiss = {
                showCheckSheet = false
                editingCheck = null
            },
            onSubmit = { checkNumber, checkType, partyName, bankName, amountRial, dueMillis, dueLabel, status, alertDays, note ->
                onSaveCheck(
                    editingCheck?.id,
                    checkNumber,
                    checkType,
                    partyName,
                    bankName,
                    amountRial,
                    dueMillis,
                    dueLabel,
                    status,
                    alertDays,
                    note,
                )
                showCheckSheet = false
                editingCheck = null
            },
        )
    }

    if (showReminderSheet) {
        ReminderEditorSheet(
            editingReminder = editingReminder,
            isSaving = isSaving,
            onDismiss = {
                showReminderSheet = false
                editingReminder = null
            },
            onSubmit = { title, note, remindMillis, completed ->
                onSaveReminder(
                    editingReminder?.id,
                    title,
                    note,
                    remindMillis,
                    completed,
                )
                showReminderSheet = false
                editingReminder = null
            },
        )
    }
}

@Composable
private fun CheckItemCard(
    check: CheckEntry,
    onEdit: () -> Unit,
    onMarkCleared: () -> Unit,
    onMarkReturned: () -> Unit,
    onMarkPending: () -> Unit,
    onDelete: () -> Unit,
) {
    val isUrgent = check.isDueAlertActive()
    val statusEnum = check.resolvedStatus()
    val typeEnum = check.resolvedType()

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isUrgent) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("check_card_${check.checkNumber}"),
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = if (typeEnum == CheckType.PAYABLE) {
                            RateUpColor.copy(alpha = 0.16f)
                        } else {
                            RateDownColor.copy(alpha = 0.16f)
                        },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = typeEnum.labelFa,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (typeEnum == CheckType.PAYABLE) RateUpColor else RateDownColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = "شماره ${PersianFormat.toPersianDigits(check.checkNumber)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Surface(
                    color = when {
                        isUrgent -> MaterialTheme.colorScheme.errorContainer
                        statusEnum == CheckStatus.CLEARED -> MaterialTheme.colorScheme.primaryContainer
                        statusEnum == CheckStatus.RETURNED -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = check.dueCountdownLabel(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isUrgent -> MaterialTheme.colorScheme.onErrorContainer
                            statusEnum == CheckStatus.CLEARED -> MaterialTheme.colorScheme.onPrimaryContainer
                            statusEnum == CheckStatus.RETURNED -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = check.partyName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    val bankPart = if (check.bankName.isNotBlank()) "بانک ${check.bankName} • " else ""
                    Text(
                        text = "${bankPart}سررسید: ${check.dueDateLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = PersianFormat.formatRial(check.amountRial),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = PersianFormat.formatToman(check.amountRial),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (check.note.isNotBlank()) {
                Text(
                    text = check.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (statusEnum == CheckStatus.PENDING) {
                        OutlinedButton(
                            onClick = onMarkCleared,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text("پاس شد")
                        }
                        TextButton(onClick = onMarkReturned) {
                            Text("برگشتی", color = MaterialTheme.colorScheme.error)
                        }
                    } else {
                        TextButton(onClick = onMarkPending) {
                            Text("بازگرداندن به در انتظار")
                        }
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "ویرایش چک",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "حذف چک",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminderItemCard(
    reminder: StoreReminder,
    onToggleComplete: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val isDue = reminder.isDueNowOrToday()
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isDue) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reminder_card_${reminder.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier.testTag("toggle_reminder_${reminder.id}"),
            ) {
                Icon(
                    imageVector = if (reminder.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = if (reminder.completed) "انجام شده" else "علامت انجام",
                    tint = if (reminder.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (reminder.completed) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (reminder.completed) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                Text(
                    text = PersianDateUtils.toJalaliDateTime(reminder.remindAtEpochMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDue) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isDue) FontWeight.Bold else FontWeight.Normal,
                )
                if (reminder.note.isNotBlank()) {
                    Text(
                        text = reminder.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "ویرایش یادآور",
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "حذف یادآور",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckEditorSheet(
    editingCheck: CheckEntry?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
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
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var checkNumber by remember(editingCheck) { mutableStateOf(editingCheck?.checkNumber ?: "") }
    var checkType by remember(editingCheck) { mutableStateOf(editingCheck?.resolvedType() ?: CheckType.PAYABLE) }
    var partyName by remember(editingCheck) { mutableStateOf(editingCheck?.partyName ?: "") }
    var bankName by remember(editingCheck) { mutableStateOf(editingCheck?.bankName ?: "") }
    var amountText by remember(editingCheck) {
        mutableStateOf(editingCheck?.amountRial?.toString() ?: "")
    }
    var dueDateMillis by remember(editingCheck) {
        mutableLongStateOf(
            editingCheck?.dueDateEpochMillis ?: PersianDateUtils.addDaysAtHour(daysFromNow = 7, hourOfDay = 9)
        )
    }
    var alertDaysBefore by remember(editingCheck) {
        mutableLongStateOf(editingCheck?.alertDaysBefore ?: 2L)
    }
    var note by remember(editingCheck) { mutableStateOf(editingCheck?.note ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedAmount = remember(amountText) {
        PricingCalculator.normalizeDigits(amountText)
            .replace(",", "")
            .replace("_", "")
            .trim()
            .toLongOrNull() ?: 0L
    }
    val dueDateLabel = remember(dueDateMillis) {
        PersianDateUtils.toJalaliFriendlyDate(dueDateMillis)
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
            Text(
                text = if (editingCheck == null) "ثبت چک جدید" else "ویرایش چک",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                CheckType.entries.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = checkType == type,
                        onClick = { checkType = type },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = CheckType.entries.size,
                        ),
                    ) {
                        Text(type.labelFa)
                    }
                }
            }

            OutlinedTextField(
                value = checkNumber,
                onValueChange = { checkNumber = it.take(40) },
                label = { Text("شماره چک / صیادی") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("check_number_input"),
            )

            OutlinedTextField(
                value = partyName,
                onValueChange = { partyName = it.take(80) },
                label = { Text("نام طرف حساب (صادرکننده یا دریافت‌کننده)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("check_party_input"),
            )

            OutlinedTextField(
                value = bankName,
                onValueChange = { bankName = it.take(60) },
                label = { Text("نام بانک (اختیاری)") },
                leadingIcon = { Icon(Icons.Filled.AccountBalance, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("مبلغ چک (ریال)") },
                supportingText = if (parsedAmount > 0L) {
                    { Text("معادل ${PersianFormat.formatToman(parsedAmount)}") }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("check_amount_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "تاریخ سررسید چک:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("check_due_date_button"),
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("سررسید: $dueDateLabel", fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0 to "امروز", 3 to "۳ روز دیگر", 7 to "۱ هفته دیگر", 15 to "۱۵ روز دیگر", 30 to "۱ ماه دیگر").forEach { (days, label) ->
                        FilterChip(
                            selected = false,
                            onClick = { dueDateMillis = PersianDateUtils.addDaysAtHour(days, 9) },
                            label = { Text(label) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "زمان هشدار قبل از سررسید:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0L to "همان روز", 1L to "۱ روز قبل", 2L to "۲ روز قبل", 3L to "۳ روز قبل", 7L to "۷ روز قبل").forEach { (days, label) ->
                        FilterChip(
                            selected = alertDaysBefore == days,
                            onClick = { alertDaysBefore = days },
                            label = { Text(label) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(120) },
                label = { Text("توضیحات (اختیاری)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    onSubmit(
                        checkNumber,
                        checkType,
                        partyName,
                        bankName,
                        parsedAmount,
                        dueDateMillis,
                        dueDateLabel,
                        editingCheck?.resolvedStatus() ?: CheckStatus.PENDING,
                        alertDaysBefore,
                        note,
                    )
                },
                enabled = !isSaving && checkNumber.trim().isNotEmpty() && partyName.trim().isNotEmpty() && parsedAmount > 0L,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_check_button"),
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
                        text = if (editingCheck == null) "ثبت چک و تنظیم هشدار" else "ذخیره تغییرات چک",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = PersianDateUtils.localEpochToUtcDatePickerMillis(dueDateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedUtc ->
                            dueDateMillis = PersianDateUtils.utcDatePickerMillisToLocalEpoch(selectedUtc, 9, 0)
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderEditorSheet(
    editingReminder: StoreReminder?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        note: String,
        remindAtEpochMillis: Long,
        completed: Boolean,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(editingReminder) { mutableStateOf(editingReminder?.title ?: "") }
    var note by remember(editingReminder) { mutableStateOf(editingReminder?.note ?: "") }

    val initialEpoch = remember(editingReminder) {
        editingReminder?.remindAtEpochMillis ?: PersianDateUtils.addDaysAtHour(daysFromNow = 1, hourOfDay = 9)
    }
    val initialCal = remember(initialEpoch) {
        Calendar.getInstance().apply { timeInMillis = initialEpoch }
    }
    var selectedDateUtcMillis by remember(editingReminder) {
        mutableLongStateOf(PersianDateUtils.localEpochToUtcDatePickerMillis(initialEpoch))
    }
    var selectedHour by remember(editingReminder) { mutableIntStateOf(initialCal.get(Calendar.HOUR_OF_DAY)) }
    var selectedMinute by remember(editingReminder) { mutableIntStateOf(initialCal.get(Calendar.MINUTE)) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val combinedEpoch = remember(selectedDateUtcMillis, selectedHour, selectedMinute) {
        PersianDateUtils.utcDatePickerMillisToLocalEpoch(selectedDateUtcMillis, selectedHour, selectedMinute)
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
            Text(
                text = if (editingReminder == null) "ثبت یادآور در روز خاص" else "ویرایش یادآور",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(100) },
                label = { Text("عنوان یادآور (مثلاً تسویه فاکتور عمده‌فروش)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reminder_title_input"),
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("توضیحات اختیاری") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reminder_date_button"),
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(PersianDateUtils.toJalaliFriendlyDate(combinedEpoch))
                }

                OutlinedButton(
                    onClick = { showTimePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("reminder_time_button"),
                ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    val timeLabel = PersianFormat.toPersianDigits(
                        String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute)
                    )
                    Text("ساعت $timeLabel")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(0 to "امروز", 1 to "فردا", 3 to "۳ روز دیگر", 7 to "هفته آینده").forEach { (days, label) ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            val target = PersianDateUtils.addDaysAtHour(days, selectedHour, selectedMinute)
                            selectedDateUtcMillis = PersianDateUtils.localEpochToUtcDatePickerMillis(target)
                        },
                        label = { Text(label) },
                    )
                }
            }

            Button(
                onClick = {
                    onSubmit(
                        title,
                        note,
                        combinedEpoch,
                        editingReminder?.completed ?: false,
                    )
                },
                enabled = !isSaving && title.trim().isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_reminder_button"),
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
                    Text("ذخیره یادآور", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDateUtcMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedDateUtcMillis = it }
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

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("انتخاب ساعت یادآوری") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedHour = timePickerState.hour
                        selectedMinute = timePickerState.minute
                        showTimePicker = false
                    }
                ) {
                    Text("تایید")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("انصراف")
                }
            },
        )
    }
}
