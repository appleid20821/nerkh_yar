package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.PersianFormat
import com.example.data.model.PricingCalculator
import com.example.data.model.RateHistoryEntry
import com.example.ui.theme.RateDownColor
import com.example.ui.theme.RateUpColor
import com.example.ui.viewmodel.StoreDashboardData
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun RateControlScreen(
    data: StoreDashboardData,
    isSaving: Boolean,
    onApplyNewRate: (newRateRial: Long, note: String) -> Unit,
    onDeleteHistory: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var usePercentMode by remember { mutableStateOf(true) }
    var percentInput by remember { mutableStateOf("3") }
    var directRateInput by remember(data.settings.currentUsdRateRial) {
        mutableStateOf(data.settings.currentUsdRateRial.toString())
    }
    var noteInput by remember { mutableStateOf("") }

    val previewNewRate = remember(
        usePercentMode,
        percentInput,
        directRateInput,
        data.settings.currentUsdRateRial,
    ) {
        if (usePercentMode) {
            val pct = PricingCalculator.normalizeDigits(percentInput)
                .replace(",", "")
                .toDoubleOrNull()
            if (pct != null && pct > -99.0 && pct <= 5000.0) {
                PricingCalculator.applyPercentToRate(data.settings.currentUsdRateRial, pct)
            } else {
                data.settings.currentUsdRateRial
            }
        } else {
            PricingCalculator.normalizeDigits(directRateInput)
                .replace(",", "")
                .replace("_", "")
                .toLongOrNull()
                ?.coerceIn(1L, 1_000_000_000L)
                ?: data.settings.currentUsdRateRial
        }
    }

    val deltaPercent = PricingCalculator.computeRateChangePercent(
        data.settings.currentUsdRateRial,
        previewNewRate,
    )

    val sampleProducts = remember(data.allProducts) {
        data.allProducts.sortedBy { it.code }.take(3)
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Rate Updater & Live Impact Simulator
            item(key = "rate_updater") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "تنظیم نرخ روز دلار",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "نرخ فعلی: ${PersianFormat.formatRial(data.settings.currentUsdRateRial)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    text = PersianFormat.formatToman(data.settings.currentUsdRateRial),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = usePercentMode,
                                onClick = { usePercentMode = true },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                modifier = Modifier.testTag("rate_mode_percent_tab"),
                            ) {
                                Text("تغییر درصدی (٪)")
                            }
                            SegmentedButton(
                                selected = !usePercentMode,
                                onClick = { usePercentMode = false },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                modifier = Modifier.testTag("rate_mode_rial_tab"),
                            ) {
                                Text("مبلغ جدید به ریال")
                            }
                        }

                        if (usePercentMode) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf("-5", "-3", "-1", "1", "2", "3", "5", "10").forEach { pct ->
                                    val label = if (pct.startsWith("-")) {
                                        "${PersianFormat.toPersianDigits(pct)}٪"
                                    } else {
                                        "+${PersianFormat.toPersianDigits(pct)}٪"
                                    }
                                    FilterChip(
                                        selected = PricingCalculator.normalizeDigits(percentInput).trim() == pct,
                                        onClick = { percentInput = pct },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("percent_chip_$pct"),
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = percentInput,
                                onValueChange = { percentInput = it },
                                label = { Text("درصد تغییر نسبت به نرخ فعلی") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rate_percent_input"),
                            )
                        } else {
                            OutlinedTextField(
                                value = directRateInput,
                                onValueChange = { directRateInput = it },
                                label = { Text("نرخ جدید هر دلار به ریال") },
                                leadingIcon = { Icon(Icons.Filled.AttachMoney, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rate_rial_input"),
                            )
                        }

                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it },
                            label = { Text("یادداشت سابقه (اختیاری)") },
                            placeholder = { Text("مثلاً: تغییر نرخ روز سه‌شنبه") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // Live Impact Preview on Store Products
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "پیش‌نمایش نرخ جدید:",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                    Text(
                                        text = PersianFormat.formatPercentDelta(deltaPercent),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (deltaPercent >= 0) RateUpColor else RateDownColor,
                                    )
                                }
                                Text(
                                    text = "${PersianFormat.formatRial(previewNewRate)} (${PersianFormat.formatToman(previewNewRate)})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )

                                if (sampleProducts.isNotEmpty()) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.15f),
                                    )
                                    Text(
                                        text = "تأثیر روی نمونه کالاهای شما:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                    )
                                    sampleProducts.forEach { prod ->
                                        val before = PricingCalculator.computeRialPrice(
                                            prod.usdValue,
                                            data.settings.currentUsdRateRial,
                                            data.settings.roundingStepRial,
                                        )
                                        val after = PricingCalculator.computeRialPrice(
                                            prod.usdValue,
                                            previewNewRate,
                                            data.settings.roundingStepRial,
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "کد ${PersianFormat.formatCode(prod.code)} • ${prod.name}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = "${PersianFormat.formatRialNumberOnly(before)} ← ${PersianFormat.formatRial(after)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val note = noteInput.trim().ifBlank {
                                    "تغییر ${PersianFormat.formatPercentDelta(deltaPercent)} نرخ دلار"
                                }
                                onApplyNewRate(previewNewRate, note)
                                noteInput = ""
                            },
                            enabled = !isSaving && previewNewRate > 0L,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("apply_rate_button"),
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text(
                                    text = "ثبت نرخ جدید و به‌روزرسانی قیمت‌ها",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            // 2. Canvas Sparkline Chart (when at least 2 entries exist)
            if (data.rateHistory.size >= 2) {
                item(key = "rate_chart") {
                    RateTrendChartCard(history = data.rateHistory)
                }
            }

            // 3. History Section Header
            item(key = "history_header") {
                Text(
                    text = "تاریخچه تغییرات نرخ دلار",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            if (data.rateHistory.isEmpty()) {
                item(key = "history_empty") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "هنوز تغییری ثبت نشده است. با ثبت اولین نرخ جدید، نمودار و تاریخچه روزانه اینجا نمایش داده می‌شود.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(
                    items = data.rateHistory,
                    key = { it.id.ifBlank { it.createdAt?.seconds?.toString() ?: it.newRateRial.toString() } },
                ) { entry ->
                    RateHistoryCard(
                        entry = entry,
                        onDelete = { onDeleteHistory(entry.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RateTrendChartCard(history: List<RateHistoryEntry>) {
    val chronological = remember(history) { history.reversed() }
    val lineColor = MaterialTheme.colorScheme.primary
    val fillTop = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val fillBottom = Color.Transparent

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "روند تغییرات نرخ دلار",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val values = chronological.map { it.newRateRial.toFloat() }
                val minVal = values.minOrNull() ?: 0f
                val maxVal = values.maxOrNull() ?: 1f
                val range = (maxVal - minVal).coerceAtLeast(1f)
                val paddingV = size.height * 0.14f
                val usableHeight = (size.height - paddingV * 2f).coerceAtLeast(1f)
                val stepX = if (values.size > 1) size.width / (values.size - 1) else size.width

                val points = values.mapIndexed { idx, v ->
                    val x = idx * stepX
                    val y = size.height - paddingV - ((v - minVal) / range) * usableHeight
                    Offset(x, y)
                }

                val strokePath = Path().apply {
                    points.forEachIndexed { idx, pt ->
                        if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(strokePath)
                    lineTo(points.last().x, size.height)
                    lineTo(points.first().x, size.height)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(listOf(fillTop, fillBottom)),
                )
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
                points.forEach { pt ->
                    drawCircle(color = lineColor, radius = 4.dp.toPx(), center = pt)
                }
            }
        }
    }
}

@Composable
private fun RateHistoryCard(
    entry: RateHistoryEntry,
    onDelete: () -> Unit,
) {
    val dateStr = remember(entry.createdAt) {
        val date = entry.createdAt?.toDate()
        if (date != null) {
            PersianFormat.toPersianDigits(
                SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(date)
            )
        } else {
            "اکنون"
        }
    }
    val deltaColor = if (entry.changePercent >= 0) RateUpColor else RateDownColor

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = PersianFormat.formatRial(entry.newRateRial),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Surface(
                        color = deltaColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = PersianFormat.formatPercentDelta(entry.changePercent),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = deltaColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = "از ${PersianFormat.formatRialNumberOnly(entry.oldRateRial)} ریال  •  $dateStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (entry.note.isNotBlank()) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (entry.id.isNotBlank()) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "حذف سابقه",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
