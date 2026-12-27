package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppCategory
import com.example.data.BankRate
import com.example.data.BesPortfolio
import com.example.data.CategoryBudgetEvaluator
import com.example.data.GoldPrice
import com.example.data.MonthlyExpectedPaymentRule
import com.example.data.PreferenceManager
import com.example.data.Transaction
import com.example.data.TransactionType
import com.example.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun getCurrencyFormat(): NumberFormat {
    return com.example.util.FormatUtil.getCurrencyFormat().apply {
        maximumFractionDigits = 0
    }
}

@Composable
fun AnalyticsScreen(
    transactions: List<Transaction>,
    goldPrices: List<GoldPrice> = emptyList(),
    bankRates: List<BankRate> = emptyList(),
    preferenceManager: PreferenceManager? = null,
    ziraatRates: List<BankRate> = emptyList(),
    besPortfolios: List<BesPortfolio> = emptyList(),
    expenseCategories: List<AppCategory> = emptyList(),
    categoryBudgetLimits: Map<String, Double> = emptyMap(),
    onSaveBudgetLimit: (String, Double?) -> Unit = { _, _ -> },
    monthlyPaymentRules: List<MonthlyExpectedPaymentRule> = emptyList()
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Genel, 1: Kişi, 2: Kıyas, 3: Gelecek

    val currentMonthEnd = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val validTransactions = remember(transactions) {
        transactions.filter { it.timestamp < currentMonthEnd }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnalyticsSegmentedTopBar(
            selectedTab = selectedTab,
            onSelectTab = { selectedTab = it },
            modifier = Modifier
                .widthIn(max = 600.dp)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
        ) {
            when (selectedTab) {
                0 -> GeneralAnalysisScreen(
                    transactions = validTransactions,
                    goldPrices = goldPrices,
                    bankRates = bankRates,
                    preferenceManager = preferenceManager,
                    ziraatRates = ziraatRates,
                    besPortfolios = besPortfolios,
                    expenseCategories = expenseCategories,
                    categoryBudgetLimits = categoryBudgetLimits,
                    onSaveBudgetLimit = onSaveBudgetLimit
                )
                1 -> PersonAnalysisScreen(
                    transactions = validTransactions
                )
                2 -> TrendAnalysisScreen(
                    transactions = validTransactions,
                    isDark = isDark
                )
                else -> FutureProjectionScreen(
                    transactions = transactions,
                    monthlyPaymentRules = monthlyPaymentRules
                )
            }
        }
    }
}

@Composable
fun GeneralAnalysisScreen(
    transactions: List<Transaction>,
    goldPrices: List<GoldPrice>,
    bankRates: List<BankRate>,
    preferenceManager: PreferenceManager?,
    ziraatRates: List<BankRate> = emptyList(),
    besPortfolios: List<BesPortfolio> = emptyList(),
    expenseCategories: List<AppCategory> = emptyList(),
    categoryBudgetLimits: Map<String, Double> = emptyMap(),
    onSaveBudgetLimit: (String, Double?) -> Unit = { _, _ -> },
    segmentedSwitcher: @Composable () -> Unit = {}
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val amber = if (isDark) CyberNeonOrange else Color(0xFFD97706)
    val indigo = if (isDark) CyberNeonPurple else Color(0xFF6366F1)
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFD8E1EC)

    var selectedTime by remember { mutableStateOf("Bu Ay") }
    val timeFilters = remember { listOf("Bu Ay", "Önceki Ay", "Son 3 Ay", "Son 6 Ay", "Bu Yıl", "Tümü") }
    val format = remember { getCurrencyFormat() }

    val bounds = remember(selectedTime) {
        if (selectedTime == "Tümü") Pair(0L, Long.MAX_VALUE) else getTimeBounds(selectedTime)
    }
    val filteredTx = remember(transactions, bounds) {
        transactions.filter { it.timestamp in bounds.first until bounds.second }
    }

    val inc = remember(filteredTx) { filteredTx.filter { it.type == TransactionType.INCOME }.sumOf { it.amount } }
    val exp = remember(filteredTx) { filteredTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount } }
    val sav = remember(filteredTx) { filteredTx.filter { it.type == TransactionType.SAVING }.sumOf { it.amount } }

    val expenseTxs = remember(filteredTx) { filteredTx.filter { it.type == TransactionType.EXPENSE } }
    val unpaidList = remember(expenseTxs) { expenseTxs.filter { !it.isPaid } }
    val unpaidTotal = remember(unpaidList) { unpaidList.sumOf { it.amount } }
    val paidExpenseRatio = remember(expenseTxs, unpaidList) {
        if (expenseTxs.isEmpty()) 1.0 else (expenseTxs.size - unpaidList.size).toDouble() / expenseTxs.size.toDouble()
    }

    // Pulse KPI calculations
    val cal = remember { Calendar.getInstance() }
    val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(28)
    val dailyBurnRate = remember(exp, selectedTime) {
        if (exp <= 0.0) 0.0 else if (selectedTime == "Bu Ay") exp / dayOfMonth else {
            val approxDays = when (selectedTime) {
                "Önceki Ay" -> 30
                "Son 3 Ay" -> 90
                "Son 6 Ay" -> 180
                "Bu Yıl" -> cal.get(Calendar.DAY_OF_YEAR).coerceAtLeast(1)
                else -> 30
            }
            exp / approxDays
        }
    }
    val projectedMonthEnd = if (selectedTime == "Bu Ay" && dailyBurnRate > 0.0) dailyBurnRate * daysInMonth else null
    val isWithinBudget = if (projectedMonthEnd != null && inc > 0.0) projectedMonthEnd <= inc else null

    val prevMonthExpense = remember(transactions) {
        val prevBounds = getTimeBounds("Önceki Ay")
        transactions.filter { it.type == TransactionType.EXPENSE && it.timestamp in prevBounds.first until prevBounds.second }
            .sumOf { it.amount }
    }
    val prevMonthDiffPct = remember(selectedTime, exp, prevMonthExpense) {
        if (selectedTime == "Bu Ay" && prevMonthExpense > 0.0 && exp > 0.0) {
            (((exp - prevMonthExpense) / prevMonthExpense) * 100.0).toInt()
        } else null
    }

    val topExpenseEntry = remember(expenseTxs) {
        expenseTxs.groupBy { it.category.ifBlank { "Diğer" } }
            .mapValues { it.value.sumOf { tx -> tx.amount } }
            .maxByOrNull { it.value }
    }
    val topExpenseSharePct = if (topExpenseEntry != null && exp > 0.0) {
        ((topExpenseEntry.value / exp) * 100.0).toInt()
    } else 0

    // Unified Portfolio Snapshot (100% synced with Anasayfa & Birikim — including vested BES!)
    val portfolioSnapshot = remember(transactions, besPortfolios, goldPrices, bankRates, ziraatRates) {
        calculatePortfolioSnapshot(
            transactions = transactions,
            besPortfolios = besPortfolios,
            goldPrices = goldPrices,
            bankRates = bankRates,
            ziraatRates = ziraatRates,
            preferenceManager = preferenceManager
        )
    }

    var selectedChartMode by remember { mutableIntStateOf(0) } // 0: Gider, 1: Gelir, 2: Birikim

    val palette = remember(isDark) {
        listOf(mint, sky, amber, indigo, coral, Color(0xFF0D9488), Color(0xFFEC4899))
    }

    val expenseItems = remember(filteredTx, palette) {
        filteredTx.filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.category.ifBlank { "Diğer" } }
            .map { (cat, list) -> Triple(cat, list.sumOf { it.amount }, list.size) }
            .sortedByDescending { it.second }
            .take(7)
            .mapIndexed { idx, (cat, amt, count) ->
                AnalyticsCategoryItem(cat, amt, count, palette[idx % palette.size])
            }
    }

    val incomeItems = remember(filteredTx, palette) {
        filteredTx.filter { it.type == TransactionType.INCOME }
            .groupBy { it.category.ifBlank { "Diğer" } }
            .map { (cat, list) -> Triple(cat, list.sumOf { it.amount }, list.size) }
            .sortedByDescending { it.second }
            .take(7)
            .mapIndexed { idx, (cat, amt, count) ->
                AnalyticsCategoryItem(cat, amt, count, palette[idx % palette.size])
            }
    }

    val savingItems = remember(portfolioSnapshot, palette) {
        val raw = mutableListOf<Triple<String, Double, String>>()
        portfolioSnapshot.assetSummaries.forEach { asset ->
            val roiSign = if (asset.profitLoss >= 0) "+" else ""
            val roiStr = "$roiSign%${String.format(Locale.US, "%.1f", asset.profitLossPercent)}"
            raw.add(Triple(asset.category, asset.currentValue, "Getiri: $roiStr"))
        }
        if (portfolioSnapshot.besTotalValue > 0.0) {
            val besPnl = portfolioSnapshot.besTotalValue - portfolioSnapshot.besPaid
            val besPct = if (portfolioSnapshot.besPaid > 0.0) (besPnl / portfolioSnapshot.besPaid) * 100.0 else 0.0
            val sign = if (besPnl >= 0) "+" else ""
            raw.add(Triple("BES Portföyü", portfolioSnapshot.besTotalValue, "Hak edişli · $sign%${String.format(Locale.US, "%.1f", besPct)}"))
        }
        raw.sortedByDescending { it.second }
            .take(7)
            .mapIndexed { idx, (name, value, sub) ->
                AnalyticsCategoryItem(name, value, 1, palette[idx % palette.size], subtitle = sub)
            }
    }

    // 6-Month Cashflow + Saving Data Points
    val monthSdf = remember { SimpleDateFormat("MMM", Locale("tr", "TR")) }
    val sixMonthPoints = remember(transactions) {
        (5 downTo 0).map { i ->
            val mCal = Calendar.getInstance().apply { add(Calendar.MONTH, -i) }
            val start = mCal.apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val end = mCal.apply {
                set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59)
            }.timeInMillis
            val mTxs = transactions.filter { it.timestamp in start..end }
            AnalyticsMonthPoint(
                label = monthSdf.format(Date(start)).replaceFirstChar { it.titlecase(Locale("tr", "TR")) },
                income = mTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                expense = mTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
                saving = mTxs.filter { it.type == TransactionType.SAVING }.sumOf { it.amount }
            )
        }
    }

    var showLimitSheet by remember { mutableStateOf(false) }
    val budgetProgressList = remember(categoryBudgetLimits, transactions) {
        CategoryBudgetEvaluator.evaluateCurrentMonth(
            limits = categoryBudgetLimits,
            transactions = transactions
        )
    }
    val currentMonthSpentByCat = remember(transactions) {
        val cmBounds = getTimeBounds("Bu Ay")
        transactions.filter {
            it.type == TransactionType.EXPENSE && it.timestamp in cmBounds.first until cmBounds.second
        }.groupBy { it.category.ifBlank { "Diğer" } }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp)
    ) {
        item(key = "analytics_cashflow_hero") {
            AnalyticsExecutiveHealthHero(
                periodLabel = selectedTime,
                income = inc,
                expense = exp,
                saving = sav,
                paidExpenseRatio = paidExpenseRatio,
                currencyFormat = format
            )
        }

        // PERIOD SELECTOR PILLS
        item(key = "analytics_periods") {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(timeFilters) { tf ->
                    val selected = selectedTime == tf
                    Surface(
                        onClick = { selectedTime = tf },
                        shape = RoundedCornerShape(11.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else if (isDark) Color(0xFF141C2B) else Color.White,
                        border = BorderStroke(0.9.dp, if (selected) MaterialTheme.colorScheme.primary else borderColor)
                    ) {
                        Text(
                            text = tf,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // 2x2 EXECUTIVE PULSE KPI GRID
        item(key = "analytics_pulse_grid") {
            AnalyticsPulseKpiGrid(
                dailyBurnRate = dailyBurnRate,
                projectedMonthEnd = projectedMonthEnd,
                isWithinBudget = isWithinBudget,
                prevMonthDiffPct = prevMonthDiffPct,
                prevMonthExpense = prevMonthExpense,
                topExpenseCategory = topExpenseEntry?.key,
                topExpenseAmount = topExpenseEntry?.value ?: 0.0,
                topExpenseSharePct = topExpenseSharePct,
                unpaidCount = unpaidList.size,
                unpaidTotal = unpaidTotal,
                currencyFormat = format
            )
        }

        // MONTHLY CATEGORY BUDGET LIMITS & ALERTS
        item(key = "analytics_budget_limits") {
            CategoryBudgetLimitsCard(
                progressItems = budgetProgressList,
                currencyFormat = format,
                onOpenLimitManager = { showLimitSheet = true }
            )
        }

        // 4. INTERACTIVE CATEGORY BREAKDOWN (GİDER / GELİR / BİRİKİM)
        item(key = "analytics_category_breakdown") {
            val activeAccent = when (selectedChartMode) {
                0 -> coral
                1 -> mint
                else -> sky
            }
            val activeItems = when (selectedChartMode) {
                0 -> expenseItems
                1 -> incomeItems
                else -> savingItems
            }
            val activeTotalLabel = when (selectedChartMode) {
                0 -> "TOPLAM GİDER"
                1 -> "TOPLAM GELİR"
                else -> "TOPLAM PORTFÖY"
            }
            val activeSubtitle = if (selectedChartMode == 2) {
                "Güncel piyasa + hak edişli BES değeri"
            } else {
                "$selectedTime · dokunarak kalem detayını gör"
            }
            val activeEmpty = when (selectedChartMode) {
                0 -> "$selectedTime döneminde gider kaydı bulunmuyor."
                1 -> "$selectedTime döneminde gelir kaydı bulunmuyor."
                else -> "Henüz kayıtlı birikim veya BES varlığı bulunmuyor."
            }

            AnalyticsCategoryBreakdownCard(
                title = "Kategori Dağılımı",
                subtitle = activeSubtitle,
                items = activeItems,
                totalLabel = activeTotalLabel,
                emptyMessage = activeEmpty,
                currencyFormat = format,
                headerAccent = activeAccent,
                modeSwitcher = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDark) Color(0xFF0D131F) else Color(0xFFF3F6FB),
                        border = BorderStroke(0.7.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                Triple(0, "Gider", coral),
                                Triple(1, "Gelir", mint),
                                Triple(2, "Birikim", sky)
                            ).forEach { (idx, label, accent) ->
                                val active = selectedChartMode == idx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (active) accent.copy(alpha = if (isDark) 0.22f else 0.14f) else Color.Transparent)
                                        .clickable { selectedChartMode = idx }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                },
                footerContent = if (selectedChartMode == 2 && portfolioSnapshot.totalCurrentValue > 0.0) {
                    {
                        val pnl = portfolioSnapshot.totalProfitLoss
                        val pnlPct = portfolioSnapshot.totalProfitLossPercent
                        val pnlColor = if (pnl >= 0) mint else coral
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PortfolioMiniFooterWell(
                                label = "Maliyet",
                                value = format.format(portfolioSnapshot.totalPaidAll),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            PortfolioMiniFooterWell(
                                label = "Güncel Değer",
                                value = format.format(portfolioSnapshot.totalCurrentValue),
                                color = sky,
                                modifier = Modifier.weight(1f)
                            )
                            PortfolioMiniFooterWell(
                                label = "Net Getiri",
                                value = "${if (pnl >= 0) "+" else ""}%${String.format(Locale.US, "%.1f", pnlPct)}",
                                color = pnlColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else null
            )
        }

        // 5. INTERACTIVE 6-MONTH CASHFLOW & SAVINGS CHART
        item(key = "analytics_six_month_flow") {
            AnalyticsSixMonthFlowCard(
                months = sixMonthPoints,
                currencyFormat = format
            )
        }
    }

    if (showLimitSheet) {
        CategoryBudgetLimitSheet(
            expenseCategories = expenseCategories,
            currentLimits = categoryBudgetLimits,
            currentMonthSpentByCategory = currentMonthSpentByCat,
            currencyFormat = format,
            onSaveLimit = onSaveBudgetLimit,
            onDismiss = { showLimitSheet = false }
        )
    }
}

@Composable
private fun PortfolioMiniFooterWell(
    label: String,
    value: String,
    color: Color,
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
                color = color,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PersonAnalysisScreen(
    transactions: List<Transaction>,
    segmentedSwitcher: @Composable () -> Unit = {}
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val amber = if (isDark) CyberNeonOrange else Color(0xFFD97706)
    val indigo = if (isDark) CyberNeonPurple else Color(0xFF6366F1)
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFD8E1EC)

    val persons = remember(transactions) {
        listOf("Tümü") + transactions.mapNotNull { it.person }.filter { it.isNotBlank() }.distinct().sorted()
    }
    var selectedPerson by remember { mutableStateOf("Tümü") }
    var selectedTime by remember { mutableStateOf("Bu Ay") }
    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
    val format = remember { getCurrencyFormat() }
    val timeFilters = remember { listOf("Bu Ay", "Önceki Ay", "Son 3 Ay", "Son 6 Ay", "Bu Yıl", "Tümü") }

    val bounds = remember(selectedTime) {
        if (selectedTime == "Tümü") Pair(0L, Long.MAX_VALUE) else getTimeBounds(selectedTime)
    }

    val periodTypeTxs = remember(transactions, selectedType, bounds) {
        transactions.filter { it.type == selectedType && it.timestamp in bounds.first until bounds.second }
    }
    val allPersonsTotal = remember(periodTypeTxs) { periodTypeTxs.sumOf { it.amount } }

    val filteredTxs = remember(periodTypeTxs, selectedPerson) {
        if (selectedPerson == "Tümü") periodTypeTxs else periodTypeTxs.filter { it.person == selectedPerson }
    }
    val totalAmount = remember(filteredTxs) { filteredTxs.sumOf { it.amount } }
    val avgAmount = if (filteredTxs.isNotEmpty()) totalAmount / filteredTxs.size else 0.0
    val shareOfAllPct = if (selectedPerson != "Tümü" && allPersonsTotal > 0.0) {
        ((totalAmount / allPersonsTotal) * 100.0).toInt()
    } else null

    val personComparisonRows = remember(periodTypeTxs) {
        periodTypeTxs.groupBy { it.person?.takeIf { p -> p.isNotBlank() } ?: "Belirtilmemiş" }
            .map { (name, list) -> Triple(name, list.sumOf { it.amount }, list.size) }
            .sortedByDescending { it.second }
    }

    val palette = remember(isDark) { listOf(coral, sky, amber, indigo, mint, Color(0xFF0D9488)) }
    val categoryItems = remember(filteredTxs, palette) {
        filteredTxs.groupBy { it.category.ifBlank { "Diğer" } }
            .map { (cat, list) -> Triple(cat, list.sumOf { it.amount }, list.size) }
            .sortedByDescending { it.second }
            .take(7)
            .mapIndexed { idx, (cat, amt, count) ->
                AnalyticsCategoryItem(cat, amt, count, palette[idx % palette.size])
            }
    }

    val activeAccent = when (selectedType) {
        TransactionType.INCOME -> mint
        TransactionType.EXPENSE -> coral
        TransactionType.SAVING -> sky
    }
    val typeLabel = when (selectedType) {
        TransactionType.INCOME -> "TOPLAM GELİR"
        TransactionType.EXPENSE -> "TOPLAM HARCAMA"
        TransactionType.SAVING -> "TOPLAM BİRİKİM"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp)
    ) {
        item(key = "person_kpi") {
            PersonExecutiveKpiCard(
                personName = selectedPerson,
                typeLabel = typeLabel,
                totalAmount = totalAmount,
                txCount = filteredTxs.size,
                avgAmount = avgAmount,
                shareOfAllPct = shareOfAllPct,
                accent = activeAccent,
                currencyFormat = format
            )
        }

        // 3. PERSON FILTER CHIPS
        item(key = "person_chips") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(persons) { person ->
                    val selected = selectedPerson == person
                    Surface(
                        onClick = { selectedPerson = person },
                        shape = RoundedCornerShape(11.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else if (isDark) Color(0xFF141C2B) else Color.White,
                        border = BorderStroke(0.9.dp, if (selected) MaterialTheme.colorScheme.primary else borderColor)
                    ) {
                        Text(
                            text = person,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // 4. TYPE SEGMENTED CONTROL + PERIOD PILLS
        item(key = "person_type_and_time") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) Color(0xFF141C2B) else Color.White,
                    border = BorderStroke(0.9.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            TransactionType.EXPENSE to "Gider",
                            TransactionType.INCOME to "Gelir",
                            TransactionType.SAVING to "Birikim"
                        ).forEach { (type, label) ->
                            val active = selectedType == type
                            val tabColor = when (type) {
                                TransactionType.INCOME -> mint
                                TransactionType.EXPENSE -> coral
                                TransactionType.SAVING -> sky
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (active) tabColor.copy(alpha = if (isDark) 0.22f else 0.13f) else Color.Transparent)
                                    .clickable { selectedType = type }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) tabColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(timeFilters) { tf ->
                        val selected = selectedTime == tf
                        Surface(
                            onClick = { selectedTime = tf },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) activeAccent.copy(alpha = if (isDark) 0.20f else 0.12f) else if (isDark) Color(0xFF141C2B) else Color.White,
                            border = BorderStroke(0.8.dp, if (selected) activeAccent else borderColor)
                        ) {
                            Text(
                                text = tf,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. ALL-PERSONS COMPARISON CARD (when viewing "Tümü" with >1 person)
        if (selectedPerson == "Tümü" && personComparisonRows.size > 1) {
            item(key = "person_comparison_share") {
                PersonComparisonShareCard(
                    personTotals = personComparisonRows,
                    accent = activeAccent,
                    currencyFormat = format,
                    onSelectPerson = { clicked ->
                        if (persons.contains(clicked)) selectedPerson = clicked
                    }
                )
            }
        }

        // 5. CATEGORY BREAKDOWN
        item(key = "person_category_breakdown") {
            AnalyticsCategoryBreakdownCard(
                title = "Kategori Dağılımı",
                subtitle = "$selectedPerson · $selectedTime",
                items = categoryItems,
                totalLabel = "SEÇİLİ DÖNEM",
                emptyMessage = "Seçilen kişi ve dönemde kayıt bulunamadı.",
                currencyFormat = format,
                headerAccent = activeAccent
            )
        }

        // 6. TOP TRANSACTIONS LEDGER CARD
        val topTxs = filteredTxs.sortedByDescending { it.amount }.take(6)
        if (topTxs.isNotEmpty()) {
            item(key = "person_top_txs") {
                val sdf = remember { SimpleDateFormat("dd MMM yyyy", Locale("tr", "TR")) }
                val cardBg = if (isDark) Color(0xFF141C2B) else Color.White
                val wellBg = if (isDark) Color(0xFF0D131F) else Color(0xFFF8FAFC)
                val wellBorder = if (isDark) Color(0xFF1F2B42) else Color(0xFFE6ECF4)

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
                                .background(activeAccent.copy(alpha = if (isDark) 0.10f else 0.06f))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "En Büyük İşlemler",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "İlk ${topTxs.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = activeAccent
                            )
                        }
                        HorizontalDivider(thickness = 0.7.dp, color = borderColor.copy(alpha = 0.8f))
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            topTxs.forEachIndexed { idx, tx ->
                                Surface(
                                    shape = RoundedCornerShape(13.dp),
                                    color = wellBg,
                                    border = BorderStroke(0.7.dp, wellBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 11.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(activeAccent.copy(alpha = if (isDark) 0.18f else 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = activeAccent
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = tx.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${tx.category} · ${sdf.format(Date(tx.timestamp))}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = format.format(tx.amount),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = activeAccent,
                                            softWrap = false,
                                            maxLines = 1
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
}

fun getTimeBounds(filter: String): Pair<Long, Long> {
    val monthStartCal = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val thisMonthStart = monthStartCal.timeInMillis
    val nextMonthStart = (monthStartCal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis

    return when (filter) {
        "Bu Ay" -> thisMonthStart to nextMonthStart
        "Önceki Ay" -> {
            val prevStart = (monthStartCal.clone() as Calendar).apply { add(Calendar.MONTH, -1) }.timeInMillis
            prevStart to thisMonthStart
        }
        "Son 3 Ay" -> {
            val start = (monthStartCal.clone() as Calendar).apply { add(Calendar.MONTH, -2) }.timeInMillis
            start to nextMonthStart
        }
        "Son 6 Ay" -> {
            val start = (monthStartCal.clone() as Calendar).apply { add(Calendar.MONTH, -5) }.timeInMillis
            start to nextMonthStart
        }
        "Son 1 Yıl" -> {
            val start = (monthStartCal.clone() as Calendar).apply { add(Calendar.MONTH, -11) }.timeInMillis
            start to nextMonthStart
        }
        "Bu Yıl" -> {
            val yearStart = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            yearStart to nextMonthStart
        }
        "Önceki Yıl" -> {
            val thisYearCal = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val end = thisYearCal.timeInMillis
            thisYearCal.add(Calendar.YEAR, -1)
            thisYearCal.timeInMillis to end
        }
        else -> 0L to nextMonthStart
    }
}
