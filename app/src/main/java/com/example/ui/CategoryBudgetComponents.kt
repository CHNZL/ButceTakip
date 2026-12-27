package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppCategory
import com.example.data.BudgetLimitStatus
import com.example.data.CategoryBudgetEvaluator
import com.example.data.CategoryBudgetProgress
import com.example.ui.theme.*
import java.text.NumberFormat

/**
 * Compact Smart Budget Alert Banner for Anasayfa.
 * Rendered ONLY when one or more categories reach >= 75% of their monthly limit.
 */
@Composable
fun HomeBudgetAlertBanner(
    alerts: List<CategoryBudgetProgress>,
    isBalanceHidden: Boolean,
    onOpenAnalytics: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (alerts.isEmpty()) return

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val amber = if (isDark) CyberNeonOrange else Color(0xFFD97706)

    val topAlert = alerts.first()
    val hasExceeded = alerts.any { it.status == BudgetLimitStatus.EXCEEDED }
    val accent = if (hasExceeded) coral else amber

    val format = remember { getCurrencyFormat() }
    val cardBg = if (isDark) Color(0xFF141C2B) else Color.White

    val headline = when {
        alerts.size == 1 && topAlert.status == BudgetLimitStatus.EXCEEDED ->
            "${topAlert.categoryName} limiti aşıldı (%${topAlert.pct})"
        alerts.size == 1 ->
            "${topAlert.categoryName} bütçesinin %${topAlert.pct}'ine ulaşıldı"
        hasExceeded -> {
            val exceededCount = alerts.count { it.status == BudgetLimitStatus.EXCEEDED }
            "$exceededCount kategoride bütçe aşıldı"
        }
        else -> "${alerts.size} kategoride bütçe sınırına yaklaşıldı"
    }

    val subtext = if (isBalanceHidden) {
        "${topAlert.categoryName} • Detay için Analiz'e dokunun"
    } else if (topAlert.status == BudgetLimitStatus.EXCEEDED) {
        "${format.format(topAlert.spentAmount)} / ${format.format(topAlert.limitAmount)} (${format.format(-topAlert.remainingAmount)} aşım)"
    } else {
        "${format.format(topAlert.spentAmount)} / ${format.format(topAlert.limitAmount)} (${format.format(topAlert.remainingAmount)} kaldı)"
    }

    Surface(
        onClick = onOpenAnalytics,
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, accent.copy(alpha = if (isDark) 0.45f else 0.36f)),
        shadowElevation = if (isDark) 0.dp else 1.5.dp,
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("home_budget_alert_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accent.copy(alpha = if (isDark) 0.14f else 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = if (isDark) 0.22f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (hasExceeded) Icons.Rounded.WarningAmber else Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtext,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Analiz'de Gör",
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Interactive Category Budget Limits Card for Analiz -> Genel Bakış.
 * Shows live monthly spending progress per limited category with semantic alerts.
 */
@Composable
fun CategoryBudgetLimitsCard(
    progressItems: List<CategoryBudgetProgress>,
    currencyFormat: NumberFormat,
    onOpenLimitManager: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val amber = if (isDark) CyberNeonOrange else Color(0xFFD97706)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)

    val cardBg = if (isDark) Color(0xFF141C2B) else Color.White
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFDCE4EF)
    val wellBg = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC)
    val wellBorder = if (isDark) Color(0xFF1F2B42) else Color(0xFFE6ECF4)
    val trackBg = if (isDark) Color(0xFF1C273B) else Color(0xFFE4ECF5)

    val alertCount = progressItems.count { it.status != BudgetLimitStatus.SAFE }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("category_budget_limits_card"),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 1.5.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(sky.copy(alpha = if (isDark) 0.10f else 0.06f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(sky.copy(alpha = if (isDark) 0.20f else 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TrackChanges,
                            contentDescription = null,
                            tint = sky,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Aylık Bütçe Limitleri",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                progressItems.isEmpty() -> "Kategori bazlı aylık harcama sınırı ekleyin"
                                alertCount > 0 -> "${progressItems.size} kategori takipte · $alertCount uyarı"
                                else -> "${progressItems.size} kategori bütçe içinde"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (alertCount > 0) amber else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = onOpenLimitManager,
                    shape = RoundedCornerShape(9.dp),
                    color = sky.copy(alpha = if (isDark) 0.18f else 0.12f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("manage_budget_limits_btn")
                ) {
                    Text(
                        text = if (progressItems.isEmpty()) "Limit Belirle" else "Düzenle",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = sky,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = borderColor.copy(alpha = 0.8f))

            if (progressItems.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TipsAndUpdates,
                        contentDescription = null,
                        tint = sky,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Örneğin Market veya Fatura kategorisine aylık limit koyduğunuzda, harcamanız sınıra yaklaşınca otomatik uyarı alırsınız.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    progressItems.forEach { item ->
                        val statusColor = when (item.status) {
                            BudgetLimitStatus.EXCEEDED -> coral
                            BudgetLimitStatus.WARNING -> amber
                            BudgetLimitStatus.SAFE -> mint
                        }
                        val fillRatio = item.ratio.coerceIn(0f, 1f)
                        Surface(
                            onClick = onOpenLimitManager,
                            shape = RoundedCornerShape(13.dp),
                            color = wellBg,
                            border = BorderStroke(
                                0.8.dp,
                                if (item.status == BudgetLimitStatus.SAFE) wellBorder else statusColor.copy(alpha = 0.40f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 11.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(statusColor)
                                        )
                                        Text(
                                            text = item.categoryName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = statusColor.copy(alpha = if (isDark) 0.16f else 0.12f)
                                    ) {
                                        Text(
                                            text = if (item.status == BudgetLimitStatus.EXCEEDED) {
                                                "%${item.pct} · ${currencyFormat.format(-item.remainingAmount)} aşım"
                                            } else {
                                                "%${item.pct} · ${currencyFormat.format(item.remainingAmount)} kaldı"
                                            },
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            maxLines = 1
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(trackBg)
                                ) {
                                    if (fillRatio > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(fillRatio)
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(statusColor)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Harcanan: ${currencyFormat.format(item.spentAmount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Limit: ${currencyFormat.format(item.limitAmount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Bottom Sheet allowing users to set, edit, or clear monthly spending limits
 * on any expense category in one streamlined list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryBudgetLimitSheet(
    expenseCategories: List<AppCategory>,
    currentLimits: Map<String, Double>,
    currentMonthSpentByCategory: Map<String, Double>,
    currencyFormat: NumberFormat,
    onSaveLimit: (String, Double?) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)

    val allCategoryNames = remember(expenseCategories, currentLimits, currentMonthSpentByCategory) {
        val seen = linkedSetOf<String>()
        val result = mutableListOf<String>()
        fun addIfNew(raw: String) {
            val clean = raw.trim()
            val norm = CategoryBudgetEvaluator.normalizeKey(clean)
            if (clean.isNotEmpty() && seen.add(norm)) {
                result.add(clean)
            }
        }
        currentLimits.keys.forEach(::addIfNew)
        expenseCategories.forEach { addIfNew(it.name) }
        currentMonthSpentByCategory.keys.forEach(::addIfNew)
        result
    }

    var editingCategory by remember { mutableStateOf<String?>(null) }
    var inputAmountText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Aylık Bütçe Limitleri",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Bir kategori seçip aylık harcama üst sınırı belirleyin",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_budget_limits_sheet")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(allCategoryNames, key = { CategoryBudgetEvaluator.normalizeKey(it) }) { catName ->
                    val normKey = CategoryBudgetEvaluator.normalizeKey(catName)
                    val matchedLimit = currentLimits.entries.firstOrNull {
                        CategoryBudgetEvaluator.normalizeKey(it.key) == normKey
                    }?.value
                    val monthSpent = currentMonthSpentByCategory.entries.firstOrNull {
                        CategoryBudgetEvaluator.normalizeKey(it.key) == normKey
                    }?.value ?: 0.0

                    val isEditingThis = editingCategory == catName
                    val chipBg = if (isDark) Color(0xFF141D2E) else Color(0xFFF6F8FC)

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = chipBg,
                        border = BorderStroke(
                            0.8.dp,
                            if (matchedLimit != null) sky.copy(alpha = 0.40f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = catName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (matchedLimit != null) {
                                            "Bu ay: ${currencyFormat.format(monthSpent)} / Limit: ${currencyFormat.format(matchedLimit)}"
                                        } else {
                                            "Bu ay harcanan: ${currencyFormat.format(monthSpent)} · Limit yok"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (matchedLimit != null && !isEditingThis) {
                                        IconButton(
                                            onClick = { onSaveLimit(catName, null) },
                                            modifier = Modifier.testTag("clear_limit_${normKey}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "$catName limitini kaldır",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = {
                                            if (isEditingThis) {
                                                editingCategory = null
                                            } else {
                                                editingCategory = catName
                                                inputAmountText = matchedLimit?.toLong()?.toString() ?: ""
                                            }
                                        },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (isEditingThis) MaterialTheme.colorScheme.surfaceVariant else sky.copy(alpha = if (isDark) 0.18f else 0.12f),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(
                                            text = when {
                                                isEditingThis -> "İptal"
                                                matchedLimit != null -> "Düzenle"
                                                else -> "Limit Koy"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isEditingThis) MaterialTheme.colorScheme.onSurface else sky,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            if (isEditingThis) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = inputAmountText,
                                        onValueChange = { raw ->
                                            inputAmountText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                        },
                                        label = { Text("Aylık Limit (₺)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            val parsed = inputAmountText.replace(",", ".").toDoubleOrNull()
                                            if (parsed != null && parsed > 0.0) {
                                                onSaveLimit(catName, parsed)
                                                editingCategory = null
                                            }
                                        },
                                        enabled = (inputAmountText.replace(",", ".").toDoubleOrNull() ?: 0.0) > 0.0,
                                        colors = ButtonDefaults.buttonColors(containerColor = mint),
                                        modifier = Modifier.height(50.dp)
                                    ) {
                                        Text("Kaydet", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
