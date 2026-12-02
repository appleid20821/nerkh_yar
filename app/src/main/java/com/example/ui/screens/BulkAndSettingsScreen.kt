package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BulkPriceUnit
import com.example.data.model.MovementType
import com.example.data.model.PersianDateUtils
import com.example.data.model.PersianFormat
import com.example.data.model.PricingCalculator
import com.example.notifications.AlertNotificationManager
import com.example.ui.components.AboutAppContent
import com.example.ui.theme.RateDownColor
import com.example.ui.theme.RateUpColor
import com.example.ui.theme.SeasonTheme
import com.example.ui.theme.seasonalColorsFor
import com.example.ui.viewmodel.StoreDashboardData

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BulkAndSettingsScreen(
    data: StoreDashboardData,
    userEmail: String?,
    selectedSeason: SeasonTheme,
    onSelectSeason: (SeasonTheme) -> Unit,
    isSaving: Boolean,
    onBulkImport: (rawText: String, unit: BulkPriceUnit, defaultCategory: String) -> Unit,
    onSaveSettings: (storeName: String, roundingStepRial: Long) -> Unit,
    onDeleteStockMovement: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var bulkText by remember { mutableStateOf("") }
    var selectedUnit by remember { mutableStateOf(BulkPriceUnit.RIAL) }
    var defaultCategory by remember { mutableStateOf("عمومی") }

    var storeName by remember(data.settings.storeName) { mutableStateOf(data.settings.storeName) }
    var roundingStep by remember(data.settings.roundingStepRial) {
        mutableStateOf(data.settings.roundingStepRial)
    }

    var notificationGranted by remember {
        mutableStateOf(AlertNotificationManager.hasNotificationPermission(context))
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationGranted = granted
        if (granted) {
            AlertNotificationManager.ensureChannel(context)
            onShowMessage("اعلان‌های هشدار سررسید چک، موجودی و یادآوری فعال شد.")
        } else {
            onShowMessage("مجوز اعلان تایید نشد؛ هشدارها داخل برنامه نمایش داده می‌شوند.")
        }
    }

    val parsedDrafts = remember(bulkText, selectedUnit, defaultCategory, data.settings.currentUsdRateRial) {
        PricingCalculator.parseBulkProductLines(
            rawText = bulkText,
            currentUsdRateRial = data.settings.currentUsdRateRial,
            unit = selectedUnit,
            defaultCategory = defaultCategory,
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 0. Notification Permission & Alert Engine Card
            item(key = "notification_settings_card") {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (notificationGranted) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        },
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = if (notificationGranted) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (notificationGranted) {
                                    "اعلان‌های هشدار فعال است"
                                } else {
                                    "فعال‌سازی اعلان‌های سررسید و موجودی"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (notificationGranted) {
                                    "هشدار سررسید چک‌ها، عدم موجودی کالا و یادآورهای روز خاص روی گوشی ارسال می‌شود."
                                } else {
                                    "برای دریافت هشدار روی گوشی، دسترسی اعلان را فعال کنید."
                                },
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (!notificationGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Button(
                                onClick = {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("enable_notifications_button"),
                            ) {
                                Text("فعال‌سازی")
                            }
                        }
                    }
                }
            }

            // 1. Bulk Product List Import Card
            item(key = "bulk_import_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ورود گروهی لیست محصولات",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "هر خط یک محصول بنویسید تا کدهای ترتیبی از #${PersianFormat.formatCode(data.settings.nextProductCode)} دریافت کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(
                                onClick = {
                                    bulkText = "کفش اسپرت روزمره - 1000000\nپیراهن نخی کلاسیک - 850000\nکیف چرم دستی - 2400000"
                                }
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("نمونه آماده")
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "واحد قیمت در لیست:",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                BulkPriceUnit.entries.forEachIndexed { index, unit ->
                                    SegmentedButton(
                                        selected = selectedUnit == unit,
                                        onClick = { selectedUnit = unit },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = BulkPriceUnit.entries.size,
                                        ),
                                    ) {
                                        Text(unit.labelFa)
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = defaultCategory,
                            onValueChange = { defaultCategory = it },
                            label = { Text("دسته‌بندی پیش‌فرض") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = bulkText,
                            onValueChange = { bulkText = it },
                            label = { Text("لیست محصولات (نام - قیمت در هر خط)") },
                            placeholder = {
                                Text("کفش اسپرت - 1000000\nشلوار جین - 1500000\nساعت مچی - 3000000")
                            },
                            minLines = 5,
                            maxLines = 10,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bulk_import_input"),
                        )

                        if (parsedDrafts.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "پیش‌نمایش کدهای اختصاصی (${PersianFormat.formatCode(parsedDrafts.size.toLong())} کالا):",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    parsedDrafts.take(6).forEachIndexed { idx, draft ->
                                        val code = data.settings.nextProductCode + idx.toLong()
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "کد ${PersianFormat.formatCode(code)} • ${draft.name}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = "${PersianFormat.formatRial(draft.initialPriceRial)} (${PersianFormat.formatUsd(draft.usdValue)})",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                        }
                                    }
                                    if (parsedDrafts.size > 6) {
                                        Text(
                                            text = "و ${PersianFormat.formatCode((parsedDrafts.size - 6).toLong())} محصول دیگر...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onBulkImport(bulkText, selectedUnit, defaultCategory)
                                bulkText = ""
                            },
                            enabled = !isSaving && parsedDrafts.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("bulk_import_submit_button"),
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(Icons.AutoMirrored.Filled.PlaylistAddCheck, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ثبت لیست و دریافت کد از ${PersianFormat.formatCode(data.settings.nextProductCode)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            // 2. Stock Movements History Card
            if (data.stockMovements.isNotEmpty()) {
                item(key = "stock_movements_history_card") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(22.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Filled.SwapVert, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "تاریخچه ورود و خروج کالا (${PersianFormat.formatCode(data.stockMovements.size.toLong())})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            data.stockMovements.take(15).forEach { mv ->
                                val mvType = mv.resolvedType()
                                val badgeColor = when (mvType) {
                                    MovementType.IN -> RateDownColor
                                    MovementType.OUT -> RateUpColor
                                    MovementType.ADJUST -> MaterialTheme.colorScheme.primary
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Surface(
                                            color = badgeColor.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(8.dp),
                                        ) {
                                            Text(
                                                text = mvType.labelFa,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "کد ${PersianFormat.formatCode(mv.productCode)} • ${mv.productName}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            val ts = mv.createdAt?.toDate()?.time
                                            val tsText = if (ts != null) PersianDateUtils.toJalaliDateTime(ts) else ""
                                            val notePart = if (mv.note.isNotBlank()) " • ${mv.note}" else ""
                                            Text(
                                                text = "تعداد: ${PersianFormat.formatCode(mv.quantity)} • مانده: ${PersianFormat.formatCode(mv.resultingStock)}$notePart${if (tsText.isNotBlank()) "\n$tsText" else ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(onClick = { onDeleteStockMovement(mv.id) }) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "حذف سابقه انبار",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2.5 Four-Season Theme Switcher Card
            item(key = "season_theme_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "رنگ تم برنامه (چهار فصل)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    text = "فصل ${selectedSeason.titleFa}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        // 2x2 grid of 4 season cards with live color swatches
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SeasonTheme.entries.chunked(2).forEach { rowSeasons ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    rowSeasons.forEach { season ->
                                        val isSelected = selectedSeason == season
                                        val palette = seasonalColorsFor(season)
                                        Surface(
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            },
                                            border = if (isSelected) {
                                                BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                            } else {
                                                null
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    onSelectSeason(season)
                                                    onShowMessage("تم «فصل ${season.titleFa}» فعال شد.")
                                                }
                                                .testTag("season_option_${season.key}"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                // Color swatch circles
                                                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(20.dp)
                                                            .clip(CircleShape)
                                                            .background(palette.swatchPrimary)
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(20.dp)
                                                            .clip(CircleShape)
                                                            .background(palette.swatchSecondary)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = season.titleFa,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        },
                                                    )
                                                    Text(
                                                        text = season.subtitleFa,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isSelected) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val nextSeason = selectedSeason.next()
                        OutlinedButton(
                            onClick = {
                                onSelectSeason(nextSeason)
                                onShowMessage("تم به «فصل ${nextSeason.titleFa}» تغییر یافت.")
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("change_theme_button"),
                        ) {
                            Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "تغییر رنگ تم (${selectedSeason.titleFa} ← ${nextSeason.titleFa})",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // 3. Store Settings & Rounding Card
            item(key = "store_settings_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "تنظیمات فروشگاه و رند قیمت",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        OutlinedTextField(
                            value = storeName,
                            onValueChange = { storeName = it },
                            label = { Text("نام فروشگاه") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("store_name_input"),
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "دقت رند کردن قیمت ریالی پس از تغییر دلار:",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                PricingCalculator.supportedRoundingSteps.forEach { (step, label) ->
                                    FilterChip(
                                        selected = roundingStep == step,
                                        onClick = { roundingStep = step },
                                        label = { Text(label) },
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { onSaveSettings(storeName, roundingStep) },
                            enabled = !isSaving && storeName.trim().isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_settings_button"),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ذخیره تنظیمات", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 4. About Developer & Features Card
            item(key = "about_app_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_app_card"),
                ) {
                    AboutAppContent(
                        onShowMessage = onShowMessage,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }

            // 5. Google Account Card
            item(key = "account_card") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "حساب کاربری همگام‌سازی ابری",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = userEmail ?: "کاربر وارد شده با گوگل",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        HorizontalDivider()
                        OutlinedButton(
                            onClick = onSignOut,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("خروج از حساب گوگل")
                        }
                    }
                }
            }
        }
    }
}
