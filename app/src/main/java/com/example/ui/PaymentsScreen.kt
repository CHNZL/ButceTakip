package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppCategory
import com.example.data.MonthlyExpectedPaymentRule
import com.example.data.MonthlyPaymentEvaluator
import com.example.data.MonthlyRuleChecklistItem
import com.example.data.Person
import com.example.data.Transaction
import com.example.data.TransactionType
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class PaymentSortOption(val label: String) {
    DUE_SOONEST("Vade Yakın"),
    AMOUNT_DESC("En Yüksek"),
    AMOUNT_ASC("En Düşük"),
    NEWEST("En Yeni")
}

@Composable
fun PaymentsScreen(
    transactions: List<Transaction>,
    onTogglePaid: (Transaction, Boolean) -> Unit = { _, _ -> },
    onAddExpense: (() -> Unit)? = null,
    onEditExpense: ((Transaction) -> Unit)? = null,
    onDeleteExpense: ((Transaction) -> Unit)? = null,
    monthlyRules: List<MonthlyExpectedPaymentRule> = emptyList(),
    expenseCategories: List<AppCategory> = emptyList(),
    persons: List<Person> = emptyList(),
    remindMissingEnabled: Boolean = true,
    onQuickEnterMissing: ((MonthlyRuleChecklistItem) -> Unit)? = null,
    onToggleMasterMissingNotif: ((Boolean) -> Unit)? = null,
    onToggleMonthlyRule: ((String, Boolean, Double?, String?) -> Unit)? = null,
    onSaveMonthlyRule: ((MonthlyExpectedPaymentRule) -> Unit)? = null,
    onDeleteMonthlyRule: ((String) -> Unit)? = null,
    onSkipMonthlyForMonth: ((String, Boolean) -> Unit)? = null,
    onSendTestMissingNotif: (((Boolean, String) -> Unit) -> Unit)? = null
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)
    val amber = if (isDark) CyberNeonOrange else Color(0xFFD97706)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val borderColor = if (isDark) Color(0xFF222E44) else Color(0xFFCBD5E1)
    val cardBg = if (isDark) Color(0xFF121826) else Color.White

    val currentMonthSdf = remember { SimpleDateFormat("MMMM yyyy", Locale("tr", "TR")) }
    val shortMonthSdf = remember { SimpleDateFormat("MMM", Locale("tr", "TR")) }
    val groupSdf = remember { SimpleDateFormat("MMMM yyyy", Locale("tr", "TR")) }
    val currentMonthName = remember { currentMonthSdf.format(Date()).uppercase(Locale("tr", "TR")) }
    val format = remember {
        com.example.util.FormatUtil.getCurrencyFormat().apply { maximumFractionDigits = 0 }
    }

    val timeAnchors = remember {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = (cal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis
        val todayMs = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        Triple(start, end, todayMs)
    }
    val startOfMonth = timeAnchors.first
    val endOfMonth = timeAnchors.second
    val today = timeAnchors.third

    var selectedFilter by remember { mutableStateOf("Tümü") }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var selectedPersonFilter by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchBar by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf(PaymentSortOption.DUE_SOONEST) }
    var showSortMenu by remember { mutableStateOf(false) }
    var isHidden by remember { mutableStateOf(false) }
    var isAnalyticsExpanded by remember { mutableStateOf(false) }
    var pendingDeleteTx by remember { mutableStateOf<Transaction?>(null) }
    var showMonthlyRulesSheet by remember { mutableStateOf(false) }

    val expenseTx = remember(transactions) {
        transactions.filter { it.type == TransactionType.EXPENSE }
    }

    // Hero KPIs always reflect the complete unfiltered month status
    val allPastDueTx = remember(expenseTx, startOfMonth) {
        expenseTx.filter { !it.isPaid && it.timestamp < startOfMonth }
    }
    val allThisMonthUnpaidTx = remember(expenseTx, startOfMonth, endOfMonth) {
        expenseTx.filter { !it.isPaid && it.timestamp in startOfMonth until endOfMonth }
    }
    val allThisMonthPaidTx = remember(expenseTx, startOfMonth, endOfMonth) {
        expenseTx.filter { it.isPaid && it.timestamp in startOfMonth until endOfMonth }
    }

    val totalDebt = remember(allThisMonthUnpaidTx) { allThisMonthUnpaidTx.sumOf { it.amount } }
    val totalPaid = remember(allThisMonthPaidTx) { allThisMonthPaidTx.sumOf { it.amount } }
    val pastDueRemaining = remember(allPastDueTx) { allPastDueTx.sumOf { it.amount } }
    val totalObligation = totalDebt + totalPaid + pastDueRemaining

    val dueSoonCount = remember(allThisMonthUnpaidTx, today) {
        allThisMonthUnpaidTx.count { tx ->
            val diff = ((tx.timestamp - today) / 86_400_000L).toInt()
            diff in 0..3
        }
    }

    val progressPct = when {
        totalObligation > 0.0 -> ((totalPaid / totalObligation) * 100).toInt().coerceIn(0, 100)
        totalPaid > 0.0 -> 100
        else -> 0
    }

    // 6-Month Expense Trend & Current Month Breakdown for Analytics Deck
    val sixMonthSeries = remember(expenseTx) {
        (5 downTo 0).map { offset ->
            val c = Calendar.getInstance().apply {
                add(Calendar.MONTH, -offset)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val st = c.timeInMillis
            val en = (c.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis
            val sum = expenseTx.filter { it.timestamp in st until en }.sumOf { it.amount }
            shortMonthSdf.format(Date(st)) to sum
        }
    }

    val thisMonthAllExpenses = remember(allThisMonthUnpaidTx, allThisMonthPaidTx) {
        allThisMonthUnpaidTx + allThisMonthPaidTx
    }
    val thisMonthGrandTotal = remember(thisMonthAllExpenses) {
        thisMonthAllExpenses.sumOf { it.amount }
    }
    val categoryBreakdown = remember(thisMonthAllExpenses, thisMonthGrandTotal) {
        if (thisMonthGrandTotal <= 0.0) emptyList()
        else thisMonthAllExpenses
            .groupBy { it.category.ifBlank { "Diğer" } }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                Triple(cat, sum, (sum / thisMonthGrandTotal).toFloat())
            }
            .sortedByDescending { it.second }
    }
    val personBreakdown = remember(thisMonthAllExpenses, thisMonthGrandTotal) {
        if (thisMonthGrandTotal <= 0.0) emptyList()
        else thisMonthAllExpenses
            .filter { !it.person.isNullOrBlank() }
            .groupBy { it.person!!.trim() }
            .map { (person, list) ->
                val sum = list.sumOf { it.amount }
                Triple(person, sum, (sum / thisMonthGrandTotal).toFloat())
            }
            .sortedByDescending { it.second }
    }

    // Apply Search, Category, Person filters & Sort to ledger sections
    fun sortList(list: List<Transaction>, paidMode: Boolean): List<Transaction> = when (sortOption) {
        PaymentSortOption.DUE_SOONEST -> if (paidMode) list.sortedByDescending { it.timestamp } else list.sortedBy { it.timestamp }
        PaymentSortOption.AMOUNT_DESC -> list.sortedByDescending { it.amount }
        PaymentSortOption.AMOUNT_ASC -> list.sortedBy { it.amount }
        PaymentSortOption.NEWEST -> list.sortedByDescending { it.timestamp }
    }

    val filteredExpenses = remember(expenseTx, searchQuery, selectedCategoryFilter, selectedPersonFilter) {
        val q = searchQuery.trim().lowercase(Locale("tr", "TR"))
        expenseTx.filter { tx ->
            val matchQuery = q.isEmpty() ||
                tx.title.lowercase(Locale("tr", "TR")).contains(q) ||
                tx.category.lowercase(Locale("tr", "TR")).contains(q) ||
                (tx.person?.lowercase(Locale("tr", "TR"))?.contains(q) == true)
            val matchCat = selectedCategoryFilter == null || tx.category.ifBlank { "Diğer" } == selectedCategoryFilter
            val matchPerson = selectedPersonFilter == null || tx.person?.trim() == selectedPersonFilter
            matchQuery && matchCat && matchPerson
        }
    }

    val pastDueTx = remember(filteredExpenses, startOfMonth, sortOption) {
        sortList(filteredExpenses.filter { !it.isPaid && it.timestamp < startOfMonth }, paidMode = false)
    }
    val thisMonthUnpaidTx = remember(filteredExpenses, startOfMonth, endOfMonth, sortOption) {
        sortList(filteredExpenses.filter { !it.isPaid && it.timestamp in startOfMonth until endOfMonth }, paidMode = false)
    }
    val thisMonthPaidTx = remember(filteredExpenses, startOfMonth, endOfMonth, sortOption) {
        sortList(filteredExpenses.filter { it.isPaid && it.timestamp in startOfMonth until endOfMonth }, paidMode = true)
    }
    val futureUnpaidTx = remember(filteredExpenses, endOfMonth, sortOption) {
        sortList(filteredExpenses.filter { !it.isPaid && it.timestamp >= endOfMonth }, paidMode = false)
    }

    val missingMonthlyItems = remember(monthlyRules, transactions) {
        MonthlyPaymentEvaluator.getMissingDueNow(
            rules = monthlyRules,
            transactions = transactions
        )
    }
    val trackedRulesCount = remember(monthlyRules) {
        monthlyRules.count { it.isEnabled }
    }

    val filterOptions = remember(
        thisMonthUnpaidTx.size,
        thisMonthPaidTx.size,
        pastDueTx.size,
        futureUnpaidTx.size
    ) {
        buildList {
            add(Triple("Tümü", pastDueTx.size + thisMonthUnpaidTx.size + thisMonthPaidTx.size + futureUnpaidTx.size, sky))
            add(Triple("Bekleyenler", thisMonthUnpaidTx.size, amber))
            if (pastDueTx.isNotEmpty()) add(Triple("Gecikenler", pastDueTx.size, coral))
            add(Triple("Ödenenler", thisMonthPaidTx.size, coral))
            if (futureUnpaidTx.isNotEmpty()) add(Triple("Gelecek", futureUnpaidTx.size, sky))
        }
    }

    // Reset filter cleanly if a conditional tab disappears (e.g. user paid the last overdue bill!)
    LaunchedEffect(pastDueTx.size, futureUnpaidTx.size) {
        if (selectedFilter == "Gecikenler" && pastDueTx.isEmpty()) selectedFilter = "Tümü"
        if (selectedFilter == "Gelecek" && futureUnpaidTx.isEmpty()) selectedFilter = "Tümü"
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 12.dp)
                .testTag("payments_screen_list"),
            contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. EXECUTIVE PAYMENT COCKPIT HERO CARD
            item(key = "payments_hero") {
                PaymentExecutiveHeroCard(
                    monthLabel = currentMonthName,
                    thisMonthUnpaidTotal = totalDebt,
                    thisMonthUnpaidCount = allThisMonthUnpaidTx.size,
                    thisMonthPaidTotal = totalPaid,
                    thisMonthPaidCount = allThisMonthPaidTx.size,
                    pastDueTotal = pastDueRemaining,
                    pastDueCount = allPastDueTx.size,
                    dueSoonCount = dueSoonCount,
                    progressPct = progressPct,
                    isHidden = isHidden,
                    onToggleVisibility = { isHidden = !isHidden },
                    onSelectFilter = { target ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedFilter = target
                    },
                    format = format
                )
            }

            // 2. HIGH-CONTRAST COMPACT ACTION & CONTROL BAR
            item(key = "payments_action_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onAddExpense != null) {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAddExpense()
                            },
                            shape = RoundedCornerShape(13.dp),
                            color = coral,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("payments_quick_add_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Yeni Ödeme Ekle",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Ödeme Ekle",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (onToggleMonthlyRule != null) {
                        val hasMissing = missingMonthlyItems.isNotEmpty()
                        val ruleAccent = if (hasMissing) amber else sky
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showMonthlyRulesSheet = true
                            },
                            shape = RoundedCornerShape(13.dp),
                            color = ruleAccent.copy(alpha = if (isDark) 0.16f else 0.11f),
                            border = BorderStroke(0.9.dp, ruleAccent.copy(alpha = 0.40f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("payments_manage_monthly_rules_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EventRepeat,
                                    contentDescription = "Aylık Takip Kuralları",
                                    tint = ruleAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = when {
                                        hasMissing -> "Takip (${missingMonthlyItems.size} eksik)"
                                        trackedRulesCount > 0 -> "Takip ($trackedRulesCount)"
                                        else -> "Aylık Takip"
                                    },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ruleAccent,
                                    softWrap = false,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            showSearchBar = !showSearchBar
                            if (!showSearchBar) searchQuery = ""
                        },
                        shape = RoundedCornerShape(13.dp),
                        color = if (showSearchBar || searchQuery.isNotBlank()) sky.copy(alpha = 0.18f) else cardBg,
                        border = BorderStroke(0.9.dp, if (showSearchBar || searchQuery.isNotBlank()) sky.copy(alpha = 0.5f) else borderColor),
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("payments_search_toggle_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Ödemelerde Ara",
                                tint = if (showSearchBar || searchQuery.isNotBlank()) sky else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Box {
                        Surface(
                            onClick = { showSortMenu = true },
                            shape = RoundedCornerShape(13.dp),
                            color = if (sortOption != PaymentSortOption.DUE_SOONEST) amber.copy(alpha = 0.16f) else cardBg,
                            border = BorderStroke(0.9.dp, if (sortOption != PaymentSortOption.DUE_SOONEST) amber.copy(alpha = 0.45f) else borderColor),
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("payments_sort_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = "Sırala",
                                    tint = if (sortOption != PaymentSortOption.DUE_SOONEST) amber else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            PaymentSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            fontWeight = if (sortOption == option) FontWeight.Bold else FontWeight.Normal,
                                            color = if (sortOption == option) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    trailingIcon = if (sortOption == option) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary) }
                                    } else null,
                                    onClick = {
                                        sortOption = option
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 2B. EXPANDABLE SEARCH BAR
            item(key = "payments_search_box") {
                AnimatedVisibility(visible = showSearchBar) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Ödeme adı, kategori veya kişi ara...", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = if (searchQuery.isNotBlank()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Temizle", modifier = Modifier.size(17.dp))
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payments_search_input")
                    )
                }
            }

            // 3. MISSING EXPECTED MONTHLY PAYMENTS CARD (HIGH PRIORITY)
            if (missingMonthlyItems.isNotEmpty()) {
                item(key = "missing_monthly_payments") {
                    MissingMonthlyPaymentsCard(
                        missingItems = missingMonthlyItems,
                        trackedCount = trackedRulesCount,
                        isHidden = isHidden,
                        onQuickEnter = { item ->
                            onQuickEnterMissing?.invoke(item) ?: onAddExpense?.invoke()
                        },
                        onSkipThisMonth = { item ->
                            onSkipMonthlyForMonth?.invoke(item.categoryName, true)
                        },
                        onManageRules = { showMonthlyRulesSheet = true }
                    )
                }
            }

            // 4. COLLAPSIBLE PAYMENT ANALYTICS DECK (Category / Person Cross-Filter + 6M Trend)
            if (categoryBreakdown.isNotEmpty() || sixMonthSeries.any { it.second > 0.0 }) {
                item(key = "payments_analytics") {
                    PaymentAnalyticsDeckCard(
                        sixMonthSeries = sixMonthSeries,
                        categoryBreakdown = categoryBreakdown,
                        personBreakdown = personBreakdown,
                        selectedCategory = selectedCategoryFilter,
                        selectedPerson = selectedPersonFilter,
                        onToggleCategoryFilter = { cat ->
                            selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat
                        },
                        onTogglePersonFilter = { person ->
                            selectedPersonFilter = if (selectedPersonFilter == person) null else person
                        },
                        isHidden = isHidden,
                        isExpanded = isAnalyticsExpanded,
                        onToggleExpanded = { isAnalyticsExpanded = !isAnalyticsExpanded },
                        format = format
                    )
                }
            }

            // 5. FILTER PILL STRIP + ACTIVE CROSS-FILTER CHIPS
            item(key = "payments_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        items(filterOptions, key = { it.first }) { (key, count, pillAccent) ->
                            val isSelected = selectedFilter == key
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedFilter = key
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) pillAccent.copy(alpha = if (isDark) 0.22f else 0.15f) else cardBg,
                                border = BorderStroke(
                                    width = if (isSelected) 1.1.dp else 0.8.dp,
                                    color = if (isSelected) pillAccent else borderColor
                                ),
                                modifier = Modifier.testTag("payment_filter_$key")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = key,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) pillAccent else MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isSelected) pillAccent.copy(alpha = 0.22f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                    ) {
                                        Text(
                                            text = count.toString(),
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) pillAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Active Cross-Filter Banner (if user filtered by category or person)
                    if (selectedCategoryFilter != null || selectedPersonFilter != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            selectedCategoryFilter?.let { cat ->
                                ActivePaymentFilterChip(
                                    label = "Kategori: $cat",
                                    accent = coral,
                                    onClear = { selectedCategoryFilter = null }
                                )
                            }
                            selectedPersonFilter?.let { person ->
                                ActivePaymentFilterChip(
                                    label = "Kişi: $person",
                                    accent = sky,
                                    onClear = { selectedPersonFilter = null }
                                )
                            }
                        }
                    }
                }
            }

            // 6. GROUPED PAYMENT LEDGER SECTIONS
            val showPastDue = selectedFilter == "Tümü" || selectedFilter == "Gecikenler"
            val showUnpaid = selectedFilter == "Tümü" || selectedFilter == "Bekleyenler"
            val showPaid = selectedFilter == "Tümü" || selectedFilter == "Ödenenler"
            val showFuture = selectedFilter == "Tümü" || selectedFilter == "Gelecek"

            if (showPastDue && pastDueTx.isNotEmpty()) {
                item(key = "section_past_due") {
                    PaymentSectionLedgerCard(
                        title = "Geciken Ödemeler",
                        count = pastDueTx.size,
                        totalText = if (isHidden) "••••" else format.format(pastDueTx.sumOf { it.amount }),
                        accentColor = coral,
                        transactions = pastDueTx,
                        isPaidSection = false,
                        forcePastDue = true,
                        todayStart = today,
                        format = format,
                        isHidden = isHidden,
                        collapsible = false,
                        onTogglePaid = onTogglePaid,
                        onEdit = onEditExpense,
                        onRequestDelete = { pendingDeleteTx = it }
                    )
                }
            }

            if (showUnpaid && thisMonthUnpaidTx.isNotEmpty()) {
                item(key = "section_this_month_unpaid") {
                    PaymentSectionLedgerCard(
                        title = "Bu Ay Ödenecekler",
                        count = thisMonthUnpaidTx.size,
                        totalText = if (isHidden) "••••" else format.format(thisMonthUnpaidTx.sumOf { it.amount }),
                        accentColor = amber,
                        transactions = thisMonthUnpaidTx,
                        isPaidSection = false,
                        forcePastDue = false,
                        todayStart = today,
                        format = format,
                        isHidden = isHidden,
                        collapsible = false,
                        onTogglePaid = onTogglePaid,
                        onEdit = onEditExpense,
                        onRequestDelete = { pendingDeleteTx = it }
                    )
                }
            }

            if (showPaid && thisMonthPaidTx.isNotEmpty()) {
                item(key = "section_this_month_paid") {
                    PaymentSectionLedgerCard(
                        title = "Bu Ay Tamamlananlar",
                        count = thisMonthPaidTx.size,
                        totalText = if (isHidden) "••••" else format.format(thisMonthPaidTx.sumOf { it.amount }),
                        accentColor = coral,
                        transactions = thisMonthPaidTx,
                        isPaidSection = true,
                        forcePastDue = false,
                        todayStart = today,
                        format = format,
                        isHidden = isHidden,
                        collapsible = selectedFilter == "Tümü",
                        initiallyExpanded = selectedFilter == "Ödenenler" || (thisMonthUnpaidTx.isEmpty() && pastDueTx.isEmpty()),
                        onTogglePaid = onTogglePaid,
                        onEdit = onEditExpense,
                        onRequestDelete = { pendingDeleteTx = it }
                    )
                }
            }

            if (showFuture && futureUnpaidTx.isNotEmpty()) {
                val groupedFuture = futureUnpaidTx.groupBy {
                    Calendar.getInstance().apply {
                        timeInMillis = it.timestamp
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                }.toSortedMap()

                groupedFuture.forEach { (monthMs, txs) ->
                    val monthTitle = groupSdf.format(Date(monthMs)).replaceFirstChar { it.titlecase(Locale("tr", "TR")) }
                    val monthTotal = txs.sumOf { it.amount }
                    item(key = "section_future_$monthMs") {
                        PaymentSectionLedgerCard(
                            title = monthTitle,
                            count = txs.size,
                            totalText = if (isHidden) "••••" else format.format(monthTotal),
                            accentColor = sky,
                            transactions = txs,
                            isPaidSection = false,
                            forcePastDue = false,
                            todayStart = today,
                            format = format,
                            isHidden = isHidden,
                            collapsible = selectedFilter == "Tümü",
                            initiallyExpanded = selectedFilter == "Gelecek",
                            onTogglePaid = onTogglePaid,
                            onEdit = onEditExpense,
                            onRequestDelete = { pendingDeleteTx = it }
                        )
                    }
                }
            }

            val hasVisibleItems = (showPastDue && pastDueTx.isNotEmpty()) ||
                (showUnpaid && thisMonthUnpaidTx.isNotEmpty()) ||
                (showPaid && thisMonthPaidTx.isNotEmpty()) ||
                (showFuture && futureUnpaidTx.isNotEmpty())

            if (!hasVisibleItems) {
                item(key = "payments_empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = cardBg,
                        border = BorderStroke(0.9.dp, borderColor)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(mint.copy(alpha = if (isDark) 0.16f else 0.11f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = mint,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = when {
                                    expenseTx.isEmpty() -> "Henüz ödeme kaydı yok"
                                    searchQuery.isNotBlank() || selectedCategoryFilter != null || selectedPersonFilter != null ->
                                        "Arama kriterine uygun ödeme yok"
                                    else -> "Bu görünümde bekleyen ödeme yok"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (expenseTx.isEmpty()) {
                                    "Kira, fatura, taksit ve düzenli giderlerini ekleyerek tek merkezden yönetebilirsin."
                                } else {
                                    "Tüm ödemeler temiz görünüyor ya da filtreleri sıfırlayıp diğer kayıtları inceleyebilirsin."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (searchQuery.isNotBlank() || selectedCategoryFilter != null || selectedPersonFilter != null) {
                                OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedCategoryFilter = null
                                        selectedPersonFilter = null
                                        selectedFilter = "Tümü"
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Filtreleri Temizle", fontWeight = FontWeight.Bold)
                                }
                            } else if (onAddExpense != null) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Button(
                                    onClick = onAddExpense,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("empty_add_payment_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Yeni Ödeme Ekle", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pendingDeleteTx != null && onDeleteExpense != null) {
        val txToDelete = pendingDeleteTx!!
        AlertDialog(
            onDismissRequest = { pendingDeleteTx = null },
            title = { Text("Ödeme Silinsin Mi?", fontWeight = FontWeight.Bold) },
            text = { Text("\"${txToDelete.title}\" (${format.format(txToDelete.amount)}) kaydı kalıcı olarak silinecek.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExpense(txToDelete)
                        pendingDeleteTx = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTx = null }) { Text("İptal") }
            }
        )
    }

    if (showMonthlyRulesSheet && onToggleMonthlyRule != null && onSaveMonthlyRule != null && onDeleteMonthlyRule != null && onSkipMonthlyForMonth != null) {
        MonthlyPaymentRemindersBottomSheet(
            rules = monthlyRules,
            expenseCategories = expenseCategories,
            transactions = transactions,
            persons = persons,
            remindMissingEnabled = remindMissingEnabled,
            onToggleMasterNotification = { onToggleMasterMissingNotif?.invoke(it) },
            onToggleItem = onToggleMonthlyRule,
            onSaveRule = onSaveMonthlyRule,
            onDeleteRule = onDeleteMonthlyRule,
            onSkipForCurrentMonth = onSkipMonthlyForMonth,
            onQuickEnterItem = onQuickEnterMissing,
            onSendTestNotification = onSendTestMissingNotif,
            onDismiss = { showMonthlyRulesSheet = false }
        )
    }
}

@Composable
private fun ActivePaymentFilterChip(
    label: String,
    accent: Color,
    onClear: () -> Unit
) {
    Surface(
        onClick = onClear,
        shape = RoundedCornerShape(9.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Filtreyi kaldır",
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}
