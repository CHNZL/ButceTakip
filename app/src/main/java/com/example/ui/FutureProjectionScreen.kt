package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MonthlyExpectedPaymentRule
import com.example.data.MonthlyPaymentEvaluator
import com.example.data.Transaction
import com.example.data.TransactionType
import com.example.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ProjectionItemSource {
    INSTALLMENT,
    SCHEDULED_EXPENSE,
    ESTIMATED_RULE,
    SCHEDULED_INCOME
}

data class ProjectedCashflowItem(
    val id: String,
    val title: String,
    val category: String,
    val amount: Double,
    val dayOfMonth: Int,
    val source: ProjectionItemSource
)

data class ProjectedMonthSummary(
    val index: Int,
    val shortLabel: String,
    val fullLabel: String,
    val scheduledExpenseTotal: Double,
    val estimatedRulesTotal: Double,
    val scheduledIncomeTotal: Double,
    val items: List<ProjectedCashflowItem>
) {
    val totalBurden: Double get() = scheduledExpenseTotal + estimatedRulesTotal
    val installmentCount: Int get() = items.count { it.source == ProjectionItemSource.INSTALLMENT }
    val scheduledExpenseCount: Int get() = items.count { it.source == ProjectionItemSource.SCHEDULED_EXPENSE }
    val estimatedRuleCount: Int get() = items.count { it.source == ProjectionItemSource.ESTIMATED_RULE }
}

private val INSTALLMENT_REGEX = Regex("""\(\s*\d+\s*/\s*\d+\s*\)""")

@Composable
fun FutureProjectionScreen(
    transactions: List<Transaction>,
    monthlyPaymentRules: List<MonthlyExpectedPaymentRule>,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val amber = if (isDark) CyberNeonOrange else Color(0xFFD97706)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFD8E1EC)
    val cardBg = if (isDark) Color(0xFF141C2B) else Color.White
    val wellBg = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC)
    val wellBorder = if (isDark) Color(0xFF1F2B42) else Color(0xFFE6ECF4)

    val format = remember { getCurrencyFormat() }
    var horizonMonths by remember { mutableIntStateOf(6) } // 6 or 12 months
    var includeEstimatedRules by remember { mutableStateOf(true) }

    val projections = remember(transactions, monthlyPaymentRules, horizonMonths, includeEstimatedRules) {
        buildFutureMonthProjections(
            transactions = transactions,
            rules = monthlyPaymentRules,
            monthCount = horizonMonths,
            includeEstimatedRules = includeEstimatedRules
        )
    }

    val totalBurden = remember(projections) { projections.sumOf { it.totalBurden } }
    val totalScheduled = remember(projections) { projections.sumOf { it.scheduledExpenseTotal } }
    val totalEstimated = remember(projections) { projections.sumOf { it.estimatedRulesTotal } }
    val totalScheduledIncome = remember(projections) { projections.sumOf { it.scheduledIncomeTotal } }
    val avgMonthlyBurden = if (projections.isNotEmpty()) totalBurden / projections.size else 0.0
    val peakMonth = remember(projections) { projections.maxByOrNull { it.totalBurden }?.takeIf { it.totalBurden > 0.0 } }

    var selectedMonthIndex by remember(projections) {
        mutableIntStateOf(
            projections.indexOfFirst { it.totalBurden > 0.0 || it.scheduledIncomeTotal > 0.0 }
                .takeIf { it >= 0 } ?: 0
        )
    }
    var expandedMonthIndex by remember(projections) {
        mutableIntStateOf(
            projections.indexOfFirst { it.items.isNotEmpty() }
                .takeIf { it >= 0 } ?: -1
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .testTag("future_projection_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp)
    ) {
        // 1. Compact Executive Summary Card
        item(key = "future_hero_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("future_projection_hero"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, borderColor),
                shadowElevation = if (isDark) 0.dp else 1.5.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GELECEK $horizonMonths AY YÜKÜ",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                letterSpacing = 0.6.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = format.format(totalBurden),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = if (totalBurden > 0.0) coral else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }

                        if (peakMonth != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = amber.copy(alpha = if (isDark) 0.18f else 0.11f),
                                border = BorderStroke(0.7.dp, amber.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = "En Yoğun Ay",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = amber,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${peakMonth.shortLabel} · ${format.format(peakMonth.totalBurden)}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = amber
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProjectionKpiWell(
                            label = "Taksit / Planlı",
                            value = format.format(totalScheduled),
                            accent = coral,
                            modifier = Modifier.weight(1f)
                        )
                        ProjectionKpiWell(
                            label = "Tahmini Sabit",
                            value = format.format(totalEstimated),
                            accent = amber,
                            modifier = Modifier.weight(1f)
                        )
                        ProjectionKpiWell(
                            label = if (totalScheduledIncome > 0.0) "Planlı Gelir" else "Aylık Ort.",
                            value = format.format(if (totalScheduledIncome > 0.0) totalScheduledIncome else avgMonthlyBurden),
                            accent = if (totalScheduledIncome > 0.0) mint else sky,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 2. Controls Row (6 Ay / 12 Ay + Estimated Rules Toggle)
        item(key = "future_controls_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(6 to "6 Ay", 12 to "12 Ay").forEach { (monthsVal, label) ->
                        val active = horizonMonths == monthsVal
                        Surface(
                            onClick = { horizonMonths = monthsVal },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else cardBg,
                            border = BorderStroke(0.9.dp, if (active) MaterialTheme.colorScheme.primary else borderColor),
                            modifier = Modifier.heightIn(min = 38.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = { includeEstimatedRules = !includeEstimatedRules },
                    shape = RoundedCornerShape(10.dp),
                    color = if (includeEstimatedRules) amber.copy(alpha = if (isDark) 0.18f else 0.11f) else cardBg,
                    border = BorderStroke(0.9.dp, if (includeEstimatedRules) amber.copy(alpha = 0.5f) else borderColor),
                    modifier = Modifier.heightIn(min = 38.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (includeEstimatedRules) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (includeEstimatedRules) amber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Aylık Sabitleri Ekle",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (includeEstimatedRules) FontWeight.Bold else FontWeight.Medium,
                            color = if (includeEstimatedRules) amber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3. Interactive Projection Bar Chart
        item(key = "future_bar_chart") {
            FutureProjectionChartCard(
                projections = projections,
                selectedIndex = selectedMonthIndex.coerceIn(0, (projections.size - 1).coerceAtLeast(0)),
                onSelectIndex = { idx ->
                    selectedMonthIndex = idx
                    expandedMonthIndex = idx
                },
                currencyFormat = format,
                isDark = isDark,
                cardBg = cardBg,
                wellBg = wellBg,
                borderColor = borderColor,
                wellBorder = wellBorder,
                coral = coral,
                amber = amber,
                mint = mint,
                sky = sky
            )
        }

        // 4. Empty notice if nothing scheduled or estimated
        if (projections.all { it.items.isEmpty() }) {
            item(key = "future_empty_state") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(0.9.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventAvailable,
                            contentDescription = null,
                            tint = sky,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Gelecek Aylar Şimdilik Tertemiz",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Taksitli harcamalar, ileri tarihli faturalar veya Ayarlar > Aylık Ödeme Takibi'ndeki sabit giderleriniz burada otomatik projeksiyon olarak listelenir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // 5. Expandable Per-Month Cards
            itemsIndexed(
                items = projections,
                key = { _, m -> "proj_month_${m.index}" }
            ) { idx, month ->
                val isExpanded = expandedMonthIndex == idx
                ProjectedMonthDetailCard(
                    month = month,
                    isExpanded = isExpanded,
                    onToggleExpand = {
                        selectedMonthIndex = idx
                        expandedMonthIndex = if (isExpanded) -1 else idx
                    },
                    currencyFormat = format,
                    isDark = isDark,
                    cardBg = cardBg,
                    wellBg = wellBg,
                    borderColor = borderColor,
                    wellBorder = wellBorder,
                    coral = coral,
                    amber = amber,
                    mint = mint,
                    sky = sky
                )
            }
        }
    }
}

@Composable
private fun FutureProjectionChartCard(
    projections: List<ProjectedMonthSummary>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    currencyFormat: NumberFormat,
    isDark: Boolean,
    cardBg: Color,
    wellBg: Color,
    borderColor: Color,
    wellBorder: Color,
    coral: Color,
    amber: Color,
    mint: Color,
    sky: Color
) {
    val activeMonth = projections.getOrNull(selectedIndex)
    val maxVal = remember(projections) {
        projections.maxOfOrNull { maxOf(it.totalBurden, it.scheduledIncomeTotal) }?.coerceAtLeast(1.0) ?: 1.0
    }
    val gridColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 1.5.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(coral.copy(alpha = if (isDark) 0.10f else 0.05f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(coral.copy(alpha = if (isDark) 0.22f else 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = coral, modifier = Modifier.size(16.dp))
                    }
                    Column {
                        Text(
                            text = "Aylık Ödeme Projeksiyonu",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Detayını açmak için aya dokunun",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LegendDotChip("Planlı", coral)
                    LegendDotChip("Sabit", amber)
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = borderColor.copy(alpha = 0.8f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activeMonth != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = wellBg,
                        border = BorderStroke(0.8.dp, wellBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeMonth.fullLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Planlı: ${currencyFormat.format(activeMonth.scheduledExpenseTotal)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = coral,
                                    fontWeight = FontWeight.Bold
                                )
                                if (activeMonth.estimatedRulesTotal > 0.0) {
                                    Text(
                                        text = "Sabit: ${currencyFormat.format(activeMonth.estimatedRulesTotal)}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = amber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                if (projections.isNotEmpty()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                            .pointerInput(projections) {
                                detectTapGestures { offset ->
                                    val colW = size.width / projections.size.toFloat()
                                    val tapped = (offset.x / colW).toInt().coerceIn(0, projections.lastIndex)
                                    onSelectIndex(tapped)
                                }
                            }
                    ) {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        for (g in 1..3) {
                            val y = size.height * (g / 4f)
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f, pathEffect = dash)
                        }

                        val slotW = size.width / projections.size.toFloat()
                        val barW = (slotW * 0.44f).coerceIn(8.dp.toPx(), 24.dp.toPx())
                        val chartH = size.height - 10.dp.toPx()

                        projections.forEachIndexed { idx, m ->
                            val isSel = idx == selectedIndex
                            val slotX = idx * slotW
                            if (isSel) {
                                drawRoundRect(
                                    color = sky.copy(alpha = if (isDark) 0.12f else 0.08f),
                                    topLeft = Offset(slotX + 2.dp.toPx(), 0f),
                                    size = Size(slotW - 4.dp.toPx(), size.height),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                )
                            }

                            val x = slotX + (slotW - barW) / 2f
                            val alpha = if (isSel) 1f else 0.60f
                            val schedH = ((m.scheduledExpenseTotal / maxVal).toFloat() * chartH)
                                .coerceAtLeast(if (m.scheduledExpenseTotal > 0.0) 4.dp.toPx() else 0f)
                            val estH = ((m.estimatedRulesTotal / maxVal).toFloat() * chartH)
                                .coerceAtLeast(if (m.estimatedRulesTotal > 0.0) 4.dp.toPx() else 0f)

                            if (schedH > 0f) {
                                drawRoundRect(
                                    color = coral.copy(alpha = alpha),
                                    topLeft = Offset(x, size.height - schedH),
                                    size = Size(barW, schedH),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                            if (estH > 0f) {
                                val topY = (size.height - schedH - estH - if (schedH > 0f) 1.5.dp.toPx() else 0f).coerceAtLeast(0f)
                                drawRoundRect(
                                    color = amber.copy(alpha = alpha),
                                    topLeft = Offset(x, topY),
                                    size = Size(barW, estH),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                            if (m.scheduledIncomeTotal > 0.0) {
                                val incY = (size.height - ((m.scheduledIncomeTotal / maxVal).toFloat() * chartH)).coerceIn(4.dp.toPx(), size.height - 4.dp.toPx())
                                drawCircle(
                                    color = mint,
                                    radius = 3.5.dp.toPx(),
                                    center = Offset(slotX + slotW / 2f, incY)
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        projections.forEachIndexed { idx, m ->
                            val isSel = idx == selectedIndex
                            Text(
                                text = m.shortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = if (projections.size > 6) 9.5.sp else 11.sp),
                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSel) sky else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectIndex(idx) }
                                    .padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectedMonthDetailCard(
    month: ProjectedMonthSummary,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    currencyFormat: NumberFormat,
    isDark: Boolean,
    cardBg: Color,
    wellBg: Color,
    borderColor: Color,
    wellBorder: Color,
    coral: Color,
    amber: Color,
    mint: Color,
    sky: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(if (isExpanded) 1.2.dp else 0.9.dp, if (isExpanded) sky.copy(alpha = 0.55f) else borderColor)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = month.fullLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val parts = buildList {
                        if (month.installmentCount > 0) add("${month.installmentCount} taksit")
                        if (month.scheduledExpenseCount > 0) add("${month.scheduledExpenseCount} planlı fatura")
                        if (month.estimatedRuleCount > 0) add("${month.estimatedRuleCount} tahmini sabit")
                        if (month.scheduledIncomeTotal > 0.0) add("gelir mevcut")
                    }
                    Text(
                        text = if (parts.isEmpty()) "Kayıtlı veya tahmini ödeme yok" else parts.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = currencyFormat.format(month.totalBurden),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (month.totalBurden > 0.0) coral else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (month.scheduledIncomeTotal > 0.0) {
                        Text(
                            text = "+${currencyFormat.format(month.scheduledIncomeTotal)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontFeatureSettings = "tnum",
                                fontSize = 10.sp
                            ),
                            color = mint,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) "Daralt" else "Genişlet",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = isExpanded && month.items.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(thickness = 0.7.dp, color = borderColor.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(2.dp))
                    month.items.forEach { item ->
                        val (badgeText, accent) = when (item.source) {
                            ProjectionItemSource.INSTALLMENT -> "Taksit" to coral
                            ProjectionItemSource.SCHEDULED_EXPENSE -> "Planlı" to sky
                            ProjectionItemSource.ESTIMATED_RULE -> "Tahmini" to amber
                            ProjectionItemSource.SCHEDULED_INCOME -> "Gelir" to mint
                        }
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = wellBg,
                            border = BorderStroke(0.7.dp, wellBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = accent.copy(alpha = if (isDark) 0.18f else 0.12f)
                                ) {
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.category} · Ayın ${item.dayOfMonth}. günü",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = (if (item.source == ProjectionItemSource.SCHEDULED_INCOME) "+" else "") +
                                        currencyFormat.format(item.amount),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectionKpiWell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(11.dp),
        color = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC),
        border = BorderStroke(0.7.dp, if (isDark) Color(0xFF1F2B42) else Color(0xFFE6ECF4))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LegendDotChip(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun buildFutureMonthProjections(
    transactions: List<Transaction>,
    rules: List<MonthlyExpectedPaymentRule>,
    monthCount: Int,
    includeEstimatedRules: Boolean
): List<ProjectedMonthSummary> {
    val trLocale = Locale("tr", "TR")
    val shortSdf = SimpleDateFormat("MMM", trLocale)
    val fullSdf = SimpleDateFormat("MMMM yyyy", trLocale)

    // Precompute latest historical expense per category/title so rules without defaultAmount use real history
    val pastExpensesSorted = transactions
        .filter { it.type == TransactionType.EXPENSE }
        .sortedByDescending { it.timestamp }

    val baseCal = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    return (1..monthCount).map { offset ->
        val mStartCal = (baseCal.clone() as Calendar).apply { add(Calendar.MONTH, offset) }
        val startMs = mStartCal.timeInMillis
        val endMs = (mStartCal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis

        val monthTxs = transactions.filter { it.timestamp in startMs until endMs }
        val unpaidMonthExpenses = monthTxs.filter { it.type == TransactionType.EXPENSE && !it.isPaid }
        val scheduledIncomes = monthTxs.filter { it.type == TransactionType.INCOME }

        val items = mutableListOf<ProjectedCashflowItem>()

        unpaidMonthExpenses.forEach { tx ->
            val cal = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
            val isInst = INSTALLMENT_REGEX.containsMatchIn(tx.title) || (tx.installments ?: 1) > 1
            items.add(
                ProjectedCashflowItem(
                    id = "tx_${tx.id}",
                    title = tx.title,
                    category = tx.category.ifBlank { "Diğer" },
                    amount = tx.amount,
                    dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                    source = if (isInst) ProjectionItemSource.INSTALLMENT else ProjectionItemSource.SCHEDULED_EXPENSE
                )
            )
        }

        var estimatedTotal = 0.0
        if (includeEstimatedRules) {
            rules.filter { it.isEnabled }.forEach { rule ->
                val targetCat = MonthlyPaymentEvaluator.normalizeKey(rule.categoryName)
                val targetLabel = MonthlyPaymentEvaluator.normalizeKey(rule.label)
                val alreadyEnteredInMonth = monthTxs.any { tx ->
                    if (tx.type != TransactionType.EXPENSE) return@any false
                    val txCat = MonthlyPaymentEvaluator.normalizeKey(tx.category)
                    val txTitle = MonthlyPaymentEvaluator.normalizeKey(tx.title)
                    txCat == targetCat || txTitle == targetCat ||
                        (targetLabel.isNotBlank() && (txCat == targetLabel || txTitle == targetLabel))
                }
                if (!alreadyEnteredInMonth) {
                    val estAmount = rule.defaultAmount?.takeIf { it > 0.0 }
                        ?: pastExpensesSorted.firstOrNull { tx ->
                            val txCat = MonthlyPaymentEvaluator.normalizeKey(tx.category)
                            val txTitle = MonthlyPaymentEvaluator.normalizeKey(tx.title)
                            txCat == targetCat || txTitle == targetCat ||
                                (targetLabel.isNotBlank() && (txCat == targetLabel || txTitle == targetLabel))
                        }?.amount
                    if (estAmount != null && estAmount > 0.0) {
                        estimatedTotal += estAmount
                        items.add(
                            ProjectedCashflowItem(
                                id = "rule_${rule.id}_$offset",
                                title = rule.displayTitle,
                                category = rule.categoryName,
                                amount = estAmount,
                                dayOfMonth = rule.remindAfterDay.coerceIn(1, 28),
                                source = ProjectionItemSource.ESTIMATED_RULE
                            )
                        )
                    }
                }
            }
        }

        scheduledIncomes.forEach { tx ->
            val cal = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
            items.add(
                ProjectedCashflowItem(
                    id = "inc_${tx.id}",
                    title = tx.title,
                    category = tx.category.ifBlank { "Gelir" },
                    amount = tx.amount,
                    dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                    source = ProjectionItemSource.SCHEDULED_INCOME
                )
            )
        }

        val sortedItems = items.sortedWith(
            compareBy<ProjectedCashflowItem> {
                if (it.source == ProjectionItemSource.SCHEDULED_INCOME) 1 else 0
            }.thenBy { it.dayOfMonth }.thenByDescending { it.amount }
        )

        ProjectedMonthSummary(
            index = offset - 1,
            shortLabel = shortSdf.format(Date(startMs)).replaceFirstChar { it.titlecase(trLocale) },
            fullLabel = fullSdf.format(Date(startMs)).replaceFirstChar { it.titlecase(trLocale) },
            scheduledExpenseTotal = unpaidMonthExpenses.sumOf { it.amount },
            estimatedRulesTotal = estimatedTotal,
            scheduledIncomeTotal = scheduledIncomes.sumOf { it.amount },
            items = sortedItems
        )
    }
}
