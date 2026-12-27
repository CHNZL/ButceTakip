package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Transaction
import com.example.data.TransactionType
import com.example.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

@Composable
fun TrendAnalysisScreen(
    transactions: List<Transaction>,
    isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
    segmentedSwitcher: @Composable () -> Unit = {}
) {
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFD8E1EC)

    val persons = remember(transactions) {
        listOf("Tüm Kişiler") + transactions.mapNotNull { it.person }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val categories = remember(transactions) {
        listOf("Tümü", "Tüm Gelirler", "Tüm Giderler", "Tüm Birikimler") +
            transactions.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }

    var selectedPerson by remember { mutableStateOf("Tüm Kişiler") }
    var selectedCategory by remember { mutableStateOf("Tümü") }

    val format = remember { getCurrencyFormat() }
    val monthFormat = remember { SimpleDateFormat("MMMM yyyy", Locale("tr", "TR")) }
    val shortMonthFormat = remember { SimpleDateFormat("MMM", Locale("tr", "TR")) }

    val filteredTransactions = remember(transactions, selectedPerson, selectedCategory) {
        transactions.filter {
            val personMatch = selectedPerson == "Tüm Kişiler" || it.person == selectedPerson
            val categoryMatch = when (selectedCategory) {
                "Tümü" -> true
                "Tüm Gelirler" -> it.type == TransactionType.INCOME
                "Tüm Giderler" -> it.type == TransactionType.EXPENSE
                "Tüm Birikimler" -> it.type == TransactionType.SAVING
                else -> it.category == selectedCategory
            }
            personMatch && categoryMatch
        }
    }

    val (thisMonthSummary, prevMonthSummary) = remember(filteredTransactions) {
        val thisBounds = getTimeBounds("Bu Ay")
        val prevBounds = getTimeBounds("Önceki Ay")
        val cmTxs = filteredTransactions.filter { it.timestamp in thisBounds.first until thisBounds.second }
        val pmTxs = filteredTransactions.filter { it.timestamp in prevBounds.first until prevBounds.second }
        Triple(
            cmTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
            cmTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
            cmTxs.filter { it.type == TransactionType.SAVING }.sumOf { it.amount }
        ) to Triple(
            pmTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
            pmTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
            pmTxs.filter { it.type == TransactionType.SAVING }.sumOf { it.amount }
        )
    }

    val monthlyData = remember(filteredTransactions) {
        val grouped = filteredTransactions.groupBy {
            Calendar.getInstance().apply {
                timeInMillis = it.timestamp
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        val sortedAsc = grouped.map { (time, txs) ->
            val income = txs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
            val expense = txs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
            val saving = txs.filter { it.type == TransactionType.SAVING }.sumOf { it.amount }

            val primaryValue = when {
                income > 0 && expense == 0.0 && saving == 0.0 -> income
                expense > 0 && income == 0.0 && saving == 0.0 -> expense
                saving > 0 && income == 0.0 && expense == 0.0 -> saving
                else -> income - expense - saving
            }

            MonthlyComparisonRow(
                timestamp = time,
                income = income,
                expense = expense,
                saving = saving,
                txCount = txs.size,
                headlineValue = primaryValue,
                isSingleType = (income > 0 && expense == 0.0 && saving == 0.0) ||
                    (expense > 0 && income == 0.0 && saving == 0.0) ||
                    (saving > 0 && income == 0.0 && expense == 0.0),
                singleType = when {
                    income > 0 && expense == 0.0 && saving == 0.0 -> TransactionType.INCOME
                    expense > 0 && income == 0.0 && saving == 0.0 -> TransactionType.EXPENSE
                    saving > 0 && income == 0.0 && expense == 0.0 -> TransactionType.SAVING
                    else -> null
                },
                diffFromPrevious = null,
                diffPercent = null
            )
        }.sortedBy { it.timestamp }

        val withDiffs = sortedAsc.mapIndexed { index, data ->
            if (index == 0) data else {
                val prev = sortedAsc[index - 1]
                val diff = data.headlineValue - prev.headlineValue
                val percent = if (abs(prev.headlineValue) > 0.0) (diff / abs(prev.headlineValue)) * 100.0 else null
                data.copy(diffFromPrevious = diff, diffPercent = percent)
            }
        }
        withDiffs.sortedByDescending { it.timestamp }
    }

    val chartMonthsAsc = remember(monthlyData) {
        monthlyData.take(7).reversed()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp)
    ) {
        item(key = "trend_mom_hero") {
            TrendExecutiveMomHeroCard(
                filterLabel = if (selectedCategory == "Tümü") "Genel" else selectedCategory,
                thisMonth = thisMonthSummary,
                prevMonth = prevMonthSummary,
                currencyFormat = format
            )
        }

        // 3. FILTER STRIP
        item(key = "trend_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(categories) { cat ->
                        val selected = selectedCategory == cat
                        Surface(
                            onClick = { selectedCategory = cat },
                            shape = RoundedCornerShape(11.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else if (isDark) Color(0xFF141C2B) else Color.White,
                            border = BorderStroke(0.9.dp, if (selected) MaterialTheme.colorScheme.primary else borderColor)
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                if (persons.size > 2) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(persons) { person ->
                            val selected = selectedPerson == person
                            Surface(
                                onClick = { selectedPerson = person },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) sky.copy(alpha = if (isDark) 0.20f else 0.12f) else if (isDark) Color(0xFF141C2B) else Color.White,
                                border = BorderStroke(0.8.dp, if (selected) sky else borderColor)
                            ) {
                                Text(
                                    text = person,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) sky else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. INTERACTIVE MONTHLY TREND BAR CHART
        if (chartMonthsAsc.size >= 2) {
            item(key = "trend_bar_chart") {
                TrendInteractiveBarCard(
                    monthsAsc = chartMonthsAsc,
                    shortMonthFormat = shortMonthFormat,
                    fullMonthFormat = monthFormat,
                    currencyFormat = format,
                    mint = mint,
                    coral = coral,
                    sky = sky
                )
            }
        }

        // 4. MONTHLY COMPARISON LEDGER
        if (monthlyData.isEmpty()) {
            item(key = "trend_empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = if (isDark) Color(0xFF141C2B) else Color.White,
                    border = BorderStroke(0.9.dp, borderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timeline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Seçilen filtrelere uygun aylık veri bulunamadı.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            item(key = "trend_monthly_list") {
                val cardBg = if (isDark) Color(0xFF141C2B) else Color.White
                val wellBg = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC)
                val wellBorder = if (isDark) Color(0xFF1F2B42) else Color(0xFFE6ECF4)
                val headerTint = sky.copy(alpha = if (isDark) 0.10f else 0.06f)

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
                                .background(headerTint)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Aylık Performans Defteri",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = sky.copy(alpha = if (isDark) 0.18f else 0.12f)
                            ) {
                                Text(
                                    text = "${monthlyData.size} Ay",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = sky,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        HorizontalDivider(thickness = 0.7.dp, color = borderColor.copy(alpha = 0.8f))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            monthlyData.forEach { row ->
                                val accentColor = when {
                                    row.singleType == TransactionType.INCOME -> mint
                                    row.singleType == TransactionType.EXPENSE -> coral
                                    row.singleType == TransactionType.SAVING -> sky
                                    row.headlineValue >= 0 -> mint
                                    else -> coral
                                }
                                val subtitleTag = when (row.singleType) {
                                    TransactionType.INCOME -> "Gelir"
                                    TransactionType.EXPENSE -> "Gider"
                                    TransactionType.SAVING -> "Birikim"
                                    null -> "Net Akış"
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = wellBg,
                                    border = BorderStroke(0.75.dp, wellBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 11.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = monthFormat.format(Date(row.timestamp))
                                                        .replaceFirstChar { it.titlecase(Locale("tr", "TR")) },
                                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "${row.txCount} işlem · $subtitleTag",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = format.format(row.headlineValue),
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = accentColor
                                                )
                                                if (row.diffFromPrevious != null) {
                                                    val isPositiveDiff = row.diffFromPrevious >= 0
                                                    val isGood = if (row.singleType == TransactionType.EXPENSE) !isPositiveDiff else isPositiveDiff
                                                    val diffColor = if (isGood) mint else coral
                                                    val arrow = if (isPositiveDiff) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward
                                                    val pctText = row.diffPercent?.let {
                                                        " (%${com.example.util.FormatUtil.getNumberFormat(1).format(abs(it))})"
                                                    } ?: ""
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                    Surface(
                                                        color = diffColor.copy(alpha = if (isDark) 0.16f else 0.11f),
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                        ) {
                                                            Icon(arrow, contentDescription = null, tint = diffColor, modifier = Modifier.size(11.dp))
                                                            Text(
                                                                text = "${format.format(abs(row.diffFromPrevious))}$pctText",
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontFamily = JetBrainsMonoFamily,
                                                                    fontFeatureSettings = "tnum",
                                                                    fontSize = 10.sp
                                                                ),
                                                                fontWeight = FontWeight.Bold,
                                                                color = diffColor
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        if (!row.isSingleType) {
                                            val vol = (row.income + row.expense + row.saving).coerceAtLeast(1.0)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isDark) Color(0xFF1B2538) else Color(0xFFE2E8F0)),
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                if (row.income > 0) {
                                                    Box(modifier = Modifier.weight((row.income / vol).toFloat().coerceAtLeast(0.03f)).fillMaxHeight().clip(CircleShape).background(mint))
                                                }
                                                if (row.expense > 0) {
                                                    Box(modifier = Modifier.weight((row.expense / vol).toFloat().coerceAtLeast(0.03f)).fillMaxHeight().clip(CircleShape).background(coral))
                                                }
                                                if (row.saving > 0) {
                                                    Box(modifier = Modifier.weight((row.saving / vol).toFloat().coerceAtLeast(0.03f)).fillMaxHeight().clip(CircleShape).background(sky))
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                if (row.income > 0) TrendMiniPill("+${format.format(row.income)}", mint, isDark)
                                                if (row.expense > 0) TrendMiniPill("-${format.format(row.expense)}", coral, isDark)
                                                if (row.saving > 0) TrendMiniPill("Birikim ${format.format(row.saving)}", sky, isDark)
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
    }
}

@Composable
private fun TrendExecutiveMomHeroCard(
    filterLabel: String,
    thisMonth: Triple<Double, Double, Double>,
    prevMonth: Triple<Double, Double, Double>,
    currencyFormat: NumberFormat
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val mint = if (isDark) Color(0xFF34D399) else Color(0xFF059669)
    val coral = if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48)
    val sky = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)

    val thisNet = thisMonth.first - thisMonth.second - thisMonth.third
    val prevNet = prevMonth.first - prevMonth.second - prevMonth.third
    val netDiff = thisNet - prevNet
    val netDiffPct = if (abs(prevNet) > 0.0) ((netDiff / abs(prevNet)) * 100.0).toInt() else null

    val incPct = if (prevMonth.first > 0.0) (((thisMonth.first - prevMonth.first) / prevMonth.first) * 100.0).toInt() else null
    val expPct = if (prevMonth.second > 0.0) (((thisMonth.second - prevMonth.second) / prevMonth.second) * 100.0).toInt() else null
    val savPct = if (prevMonth.third > 0.0) (((thisMonth.third - prevMonth.third) / prevMonth.third) * 100.0).toInt() else null

    fun fmtPct(p: Int?): String = if (p == null) "—" else "${if (p >= 0) "+" else ""}%$p"

    val vol = (thisMonth.first + thisMonth.second + thisMonth.third).coerceAtLeast(1.0)
    val statusColor = if (netDiff >= 0.0) mint else coral

    val surfaceColor = MaterialTheme.colorScheme.surface
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFDCE4EF)
    val chipBg = if (isDark) Color(0xFF141D2E) else Color(0xFFF4F7FB)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 1.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "BU AY vs ÖNCEKİ AY",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(shape = RoundedCornerShape(6.dp), color = chipBg) {
                            Text(
                                text = filterLabel,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${if (thisNet > 0.0) "+" else ""}${currencyFormat.format(thisNet)}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (thisNet < 0.0) coral else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = statusColor.copy(alpha = if (isDark) 0.16f else 0.11f),
                    border = BorderStroke(0.6.dp, statusColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = if (netDiffPct != null) {
                            "${if (netDiffPct >= 0) "↗ +" else "↘ "}$netDiffPct%"
                        } else {
                            "Önc: ${currencyFormat.format(prevNet)}"
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        maxLines = 1
                    )
                }
            }

            if (thisMonth.first > 0.0 || thisMonth.second > 0.0 || thisMonth.third > 0.0) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(chipBg),
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                    ) {
                        if (thisMonth.first > 0.0) Box(modifier = Modifier.fillMaxHeight().weight((thisMonth.first / vol).toFloat()).background(mint))
                        if (thisMonth.second > 0.0) Box(modifier = Modifier.fillMaxHeight().weight((thisMonth.second / vol).toFloat()).background(coral))
                        if (thisMonth.third > 0.0) Box(modifier = Modifier.fillMaxHeight().weight((thisMonth.third / vol).toFloat()).background(sky))
                    }
                    Text(
                        text = "Önceki aya göre: Gelir ${fmtPct(incPct)} · Gider ${fmtPct(expPct)} · Birikim ${fmtPct(savPct)}",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TrendMiniStatChip("Gelir", currencyFormat.format(thisMonth.first), mint, chipBg, Modifier.weight(1f))
                TrendMiniStatChip("Gider", currencyFormat.format(thisMonth.second), coral, chipBg, Modifier.weight(1f))
                TrendMiniStatChip("Birikim", currencyFormat.format(thisMonth.third), sky, chipBg, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TrendMiniStatChip(
    label: String,
    value: String,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(shape = RoundedCornerShape(11.dp), color = containerColor, modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(accentColor))
                Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TrendInteractiveBarCard(
    monthsAsc: List<MonthlyComparisonRow>,
    shortMonthFormat: SimpleDateFormat,
    fullMonthFormat: SimpleDateFormat,
    currencyFormat: NumberFormat,
    mint: Color,
    coral: Color,
    sky: Color
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardBg = if (isDark) Color(0xFF141C2B) else Color.White
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFDCE4EF)
    val wellBg = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC)
    val wellBorder = if (isDark) Color(0xFF1F2B42) else Color(0xFFE6ECF4)
    val gridColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0)

    var selectedIdx by remember(monthsAsc) { mutableIntStateOf(monthsAsc.lastIndex.coerceAtLeast(0)) }
    val active = monthsAsc.getOrNull(selectedIdx)
    val maxAbs = remember(monthsAsc) {
        monthsAsc.maxOfOrNull { abs(it.headlineValue) }?.coerceAtLeast(1.0) ?: 1.0
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 1.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (active != null) {
                val activeColor = when {
                    active.singleType == TransactionType.INCOME -> mint
                    active.singleType == TransactionType.EXPENSE -> coral
                    active.singleType == TransactionType.SAVING -> sky
                    active.headlineValue >= 0 -> mint
                    else -> coral
                }
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = wellBg,
                    border = BorderStroke(0.8.dp, wellBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fullMonthFormat.format(Date(active.timestamp))
                                    .replaceFirstChar { it.titlecase(Locale("tr", "TR")) },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${active.txCount} işlem",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = currencyFormat.format(active.headlineValue),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = activeColor
                        )
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .pointerInput(monthsAsc) {
                        detectTapGestures { offset ->
                            val colW = size.width / monthsAsc.size.toFloat()
                            selectedIdx = (offset.x / colW).toInt().coerceIn(0, monthsAsc.lastIndex)
                        }
                    }
            ) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                for (g in 1..2) {
                    val y = size.height * (g / 3f)
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f, pathEffect = dash)
                }

                val slotW = size.width / monthsAsc.size.toFloat()
                val barW = (slotW * 0.42f).coerceIn(12.dp.toPx(), 26.dp.toPx())
                val chartH = size.height - 8.dp.toPx()

                monthsAsc.forEachIndexed { idx, row ->
                    val isSel = idx == selectedIdx
                    val barColor = when {
                        row.singleType == TransactionType.INCOME -> mint
                        row.singleType == TransactionType.EXPENSE -> coral
                        row.singleType == TransactionType.SAVING -> sky
                        row.headlineValue >= 0 -> mint
                        else -> coral
                    }
                    val ratio = (abs(row.headlineValue) / maxAbs).toFloat().coerceIn(0f, 1f)
                    val h = (ratio * chartH).coerceAtLeast(if (abs(row.headlineValue) > 0) 6.dp.toPx() else 2.dp.toPx())
                    val left = idx * slotW + (slotW - barW) / 2f
                    drawRoundRect(
                        color = barColor.copy(alpha = if (isSel) 1f else 0.42f),
                        topLeft = Offset(left, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                monthsAsc.forEachIndexed { idx, row ->
                    val isSel = idx == selectedIdx
                    Text(
                        text = shortMonthFormat.format(Date(row.timestamp))
                            .replaceFirstChar { it.titlecase(Locale("tr", "TR")) },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedIdx = idx }
                            .padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendMiniPill(text: String, color: Color, isDark: Boolean) {
    Surface(
        color = color.copy(alpha = if (isDark) 0.16f else 0.11f),
        shape = RoundedCornerShape(7.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontFeatureSettings = "tnum",
                fontSize = 10.5.sp
            ),
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

data class MonthlyComparisonRow(
    val timestamp: Long,
    val income: Double,
    val expense: Double,
    val saving: Double,
    val txCount: Int,
    val headlineValue: Double,
    val isSingleType: Boolean,
    val singleType: TransactionType?,
    val diffFromPrevious: Double?,
    val diffPercent: Double?
)
