package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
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
import com.example.data.Transaction
import com.example.data.TransactionType
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class IncomeSortOption(val label: String) {
    NEWEST("En Yeni"),
    HIGHEST("En Yüksek"),
    LOWEST("En Düşük")
}

@Composable
fun IncomesScreen(
    transactions: List<Transaction>,
    onAddIncome: (() -> Unit)? = null,
    onEditIncome: ((Transaction) -> Unit)? = null,
    onDeleteIncome: ((Transaction) -> Unit)? = null,
    onRepeatIncome: ((Transaction) -> Unit)? = null
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)

    val format = remember {
        com.example.util.FormatUtil.getCurrencyFormat().apply { maximumFractionDigits = 0 }
    }
    val monthYearSdf = remember { SimpleDateFormat("MMMM yyyy", Locale("tr", "TR")) }
    val shortMonthSdf = remember { SimpleDateFormat("MMM", Locale("tr", "TR")) }
    val currentMonthName = remember { monthYearSdf.format(Date()).uppercase(Locale("tr", "TR")) }

    val timeBounds = remember {
        val calThisStart = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val thisStart = calThisStart.timeInMillis
        val thisEnd = (calThisStart.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis
        val prevStart = (calThisStart.clone() as Calendar).apply { add(Calendar.MONTH, -1) }.timeInMillis
        val threeMStart = (calThisStart.clone() as Calendar).apply { add(Calendar.MONTH, -2) }.timeInMillis
        listOf(thisStart, thisEnd, prevStart, threeMStart)
    }
    val thisMonthStart = timeBounds[0]
    val thisMonthEnd = timeBounds[1]
    val prevMonthStart = timeBounds[2]
    val threeMonthsStart = timeBounds[3]

    val incomeTx = remember(transactions) {
        transactions.filter { it.type == TransactionType.INCOME }
    }
    val thisMonthIncomes = remember(incomeTx, thisMonthStart, thisMonthEnd) {
        incomeTx.filter { it.timestamp in thisMonthStart until thisMonthEnd }
    }
    val prevMonthIncomes = remember(incomeTx, prevMonthStart, thisMonthStart) {
        incomeTx.filter { it.timestamp in prevMonthStart until thisMonthStart }
    }

    val totalThisMonth = remember(thisMonthIncomes) { thisMonthIncomes.sumOf { it.amount } }
    val totalPrevMonth = remember(prevMonthIncomes) { prevMonthIncomes.sumOf { it.amount } }
    val momPct = remember(totalThisMonth, totalPrevMonth) {
        if (totalPrevMonth > 0.0) ((totalThisMonth - totalPrevMonth) / totalPrevMonth) * 100.0 else null
    }

    // Smart CFO helper: find a regular income from last month that hasn't been logged yet this month
    val pendingRepeatFromPrevMonth = remember(prevMonthIncomes, thisMonthIncomes) {
        val loggedKeysThisMonth = thisMonthIncomes.map {
            "${it.title.trim().lowercase(Locale("tr", "TR"))}|${it.category.trim().lowercase(Locale("tr", "TR"))}"
        }.toSet()
        prevMonthIncomes
            .filter { isRegularIncomeTx(it) }
            .filter { prev ->
                val key = "${prev.title.trim().lowercase(Locale("tr", "TR"))}|${prev.category.trim().lowercase(Locale("tr", "TR"))}"
                key !in loggedKeysThisMonth
            }
            .maxByOrNull { it.amount }
    }

    // 6-Month Income Trend Series
    val sixMonthSeries = remember(incomeTx) {
        (5 downTo 0).map { offset ->
            val c = Calendar.getInstance().apply {
                add(Calendar.MONTH, -offset)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = c.timeInMillis
            val end = (c.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis
            val sum = incomeTx.filter { it.timestamp in start until end }.sumOf { it.amount }
            shortMonthSdf.format(Date(start)) to sum
        }
    }
    val sixMonthActiveAvg = remember(sixMonthSeries) {
        val active = sixMonthSeries.map { it.second }.filter { it > 0.0 }
        if (active.isNotEmpty()) active.average() else 0.0
    }

    var isBalanceHidden by remember { mutableStateOf(false) }
    var selectedPeriod by remember { mutableStateOf("Bu Ay") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedPerson by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchVisible by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf(IncomeSortOption.NEWEST) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showAnalyticsDeck by remember { mutableStateOf(true) }

    val periodIncomes = remember(incomeTx, selectedPeriod, thisMonthStart, thisMonthEnd, prevMonthStart, threeMonthsStart) {
        when (selectedPeriod) {
            "Bu Ay" -> incomeTx.filter { it.timestamp in thisMonthStart until thisMonthEnd }
            "Önceki Ay" -> incomeTx.filter { it.timestamp in prevMonthStart until thisMonthStart }
            "3 Ay" -> incomeTx.filter { it.timestamp in threeMonthsStart until thisMonthEnd }
            else -> incomeTx
        }
    }

    val uniqueCategories = remember(periodIncomes) {
        periodIncomes.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val uniquePersons = remember(periodIncomes) {
        periodIncomes.mapNotNull { it.person?.takeIf { p -> p.isNotBlank() } }.distinct().sorted()
    }

    val categoryBreakdown = remember(periodIncomes) {
        val total = periodIncomes.sumOf { it.amount }.coerceAtLeast(1.0)
        periodIncomes
            .groupBy { it.category.ifBlank { "Diğer" } }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                Triple(cat, sum, (sum / total).toFloat().coerceIn(0f, 1f))
            }
            .sortedByDescending { it.second }
    }

    val personBreakdown = remember(periodIncomes) {
        val total = periodIncomes.sumOf { it.amount }.coerceAtLeast(1.0)
        periodIncomes
            .filter { !it.person.isNullOrBlank() }
            .groupBy { it.person!!.trim() }
            .map { (person, list) ->
                val sum = list.sumOf { it.amount }
                Triple(person, sum, (sum / total).toFloat().coerceIn(0f, 1f))
            }
            .sortedByDescending { it.second }
    }

    val displayedIncomes = remember(periodIncomes, selectedCategory, selectedPerson, searchQuery, sortOption) {
        val q = searchQuery.trim().lowercase(Locale("tr", "TR"))
        val filtered = periodIncomes.filter { tx ->
            val catOk = selectedCategory == null || tx.category == selectedCategory
            val personOk = selectedPerson == null || tx.person == selectedPerson
            val searchOk = q.isEmpty() ||
                tx.title.lowercase(Locale("tr", "TR")).contains(q) ||
                tx.category.lowercase(Locale("tr", "TR")).contains(q) ||
                (tx.person?.lowercase(Locale("tr", "TR"))?.contains(q) == true)
            catOk && personOk && searchOk
        }
        when (sortOption) {
            IncomeSortOption.NEWEST -> filtered.sortedByDescending { it.timestamp }
            IncomeSortOption.HIGHEST -> filtered.sortedByDescending { it.amount }
            IncomeSortOption.LOWEST -> filtered.sortedBy { it.amount }
        }
    }

    val displayedTotal = remember(displayedIncomes) { displayedIncomes.sumOf { it.amount } }
    val regularTotal = remember(displayedIncomes) {
        displayedIncomes.filter { isRegularIncomeTx(it) }.sumOf { it.amount }
    }
    val extraTotal = (displayedTotal - regularTotal).coerceAtLeast(0.0)

    val capsuleBg = if (isDark) Color(0xFF101624) else Color(0xFFE2E8F0)
    val capsuleBorder = if (isDark) Color(0xFF222E44) else Color(0xFFCBD5E1)
    val toolbarSurface = if (isDark) Color(0xFF121826) else Color.White

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. SIGNATURE METALLIC EMERALD INCOME VAULT HERO CARD (aligned to exact top Y across all tabs)
            item {
                IncomeExecutiveHeroCard(
                    periodTag = if (selectedPeriod == "Bu Ay") currentMonthName else selectedPeriod.uppercase(Locale("tr", "TR")),
                    displayedTotal = displayedTotal,
                    displayedCount = displayedIncomes.size,
                    regularTotal = regularTotal,
                    extraTotal = extraTotal,
                    totalThisMonth = totalThisMonth,
                    totalPrevMonth = totalPrevMonth,
                    sixMonthAvg = sixMonthActiveAvg,
                    momPct = momPct,
                    showMomBadge = selectedPeriod == "Bu Ay",
                    isBalanceHidden = isBalanceHidden,
                    onToggleVisibility = { isBalanceHidden = !isBalanceHidden },
                    format = format
                )
            }

            // 2. COMPACT PERIOD SELECTOR CAPSULE
            item {
                val periods = listOf("Bu Ay", "Önceki Ay", "3 Ay", "Tümü")
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = capsuleBg,
                    border = BorderStroke(0.8.dp, capsuleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        periods.forEach { period ->
                            val selected = selectedPeriod == period
                            Surface(
                                onClick = {
                                    selectedPeriod = period
                                    selectedCategory = null
                                    selectedPerson = null
                                },
                                shape = RoundedCornerShape(11.dp),
                                color = if (selected) {
                                    if (isDark) mint.copy(alpha = 0.22f) else Color.White
                                } else Color.Transparent,
                                border = if (selected) {
                                    BorderStroke(0.8.dp, mint.copy(alpha = if (isDark) 0.55f else 0.40f))
                                } else null,
                                shadowElevation = if (selected && !isDark) 1.5.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("income_period_${period.lowercase(Locale("tr", "TR"))}")
                            ) {
                                Text(
                                    text = period,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) mint else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    softWrap = false,
                                    maxLines = 1,
                                    modifier = Modifier.padding(vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. COLOR-CODED QUICK ENTRY & SMART 1-TAP REPEAT ACTION BAR
            if (onAddIncome != null || (pendingRepeatFromPrevMonth != null && onRepeatIncome != null)) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onAddIncome != null) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAddIncome()
                                    }
                                    .testTag("incomes_quick_add_btn"),
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, mint.copy(alpha = if (isDark) 0.48f else 0.38f)),
                                shadowElevation = if (isDark) 0.dp else 1.5.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = if (isDark) {
                                                    listOf(mint.copy(alpha = 0.22f), mint.copy(alpha = 0.09f))
                                                } else {
                                                    listOf(mint.copy(alpha = 0.14f), Color.White)
                                                }
                                            )
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(mint)
                                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFF041C13) else Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Yeni Gelir Ekle",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color(0xFFF8FAFC) else mint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (pendingRepeatFromPrevMonth != null && onRepeatIncome != null) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onRepeatIncome(pendingRepeatFromPrevMonth)
                                    }
                                    .testTag("incomes_smart_repeat_btn"),
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, sky.copy(alpha = if (isDark) 0.45f else 0.36f)),
                                shadowElevation = if (isDark) 0.dp else 1.5.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = if (isDark) {
                                                    listOf(sky.copy(alpha = 0.20f), sky.copy(alpha = 0.08f))
                                                } else {
                                                    listOf(sky.copy(alpha = 0.13f), Color.White)
                                                }
                                            )
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(sky),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Replay,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFF041926) else Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Tekrarla: ${pendingRepeatFromPrevMonth.title}",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color(0xFFF8FAFC) else sky,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isBalanceHidden) "••••" else format.format(pendingRepeatFromPrevMonth.amount),
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. COMPACT LEDGER HEADER + INLINE SEARCH & SORT TOOLBAR (Ledger comes right away!)
            if (periodIncomes.isNotEmpty() || searchQuery.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "GELİR DEFTERİ",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (selectedCategory != null || selectedPerson != null) {
                                    Surface(
                                        onClick = {
                                            selectedCategory = null
                                            selectedPerson = null
                                        },
                                        shape = RoundedCornerShape(7.dp),
                                        color = mint.copy(alpha = 0.16f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "Filtre Aktif",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = mint
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Filtreyi Temizle",
                                                tint = mint,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Compact Search Toggle
                                Surface(
                                    onClick = {
                                        isSearchVisible = !isSearchVisible
                                        if (!isSearchVisible) searchQuery = ""
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSearchVisible || searchQuery.isNotEmpty()) {
                                        mint.copy(alpha = if (isDark) 0.20f else 0.14f)
                                    } else toolbarSurface,
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (isSearchVisible || searchQuery.isNotEmpty()) mint.copy(alpha = 0.45f) else capsuleBorder
                                    ),
                                    modifier = Modifier.testTag("incomes_search_toggle")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isSearchVisible) Icons.Rounded.SearchOff else Icons.Rounded.Search,
                                            contentDescription = "Gelirlerde Ara",
                                            tint = if (isSearchVisible || searchQuery.isNotEmpty()) mint else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                // Compact Sort Pill
                                Box {
                                    Surface(
                                        onClick = { showSortMenu = true },
                                        shape = RoundedCornerShape(10.dp),
                                        color = toolbarSurface,
                                        border = BorderStroke(0.8.dp, capsuleBorder),
                                        modifier = Modifier.testTag("incomes_sort_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapVert,
                                                contentDescription = "Sırala",
                                                tint = mint,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = sortOption.label,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                softWrap = false,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false }
                                    ) {
                                        IncomeSortOption.entries.forEach { opt ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        opt.label,
                                                        fontWeight = if (opt == sortOption) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                leadingIcon = {
                                                    if (opt == sortOption) {
                                                        Icon(
                                                            Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            tint = mint,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    sortOption = opt
                                                    showSortMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Collapsible Inline Search Field (Zero dead space when closed)
                        AnimatedVisibility(visible = isSearchVisible || searchQuery.isNotEmpty()) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Başlık, kaynak veya kişi ara...", style = MaterialTheme.typography.bodySmall) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(17.dp))
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Temizle", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(13.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("incomes_search_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = toolbarSurface,
                                    unfocusedContainerColor = toolbarSurface,
                                    focusedBorderColor = mint,
                                    unfocusedBorderColor = capsuleBorder
                                )
                            )
                        }

                        // Compact Custom Filter Pills (only when 2+ categories or persons exist)
                        if (uniqueCategories.size > 1 || uniquePersons.size > 1) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (uniqueCategories.size > 1) {
                                    items(uniqueCategories) { cat ->
                                        val sel = selectedCategory == cat
                                        IncomeCustomFilterPill(
                                            label = cat,
                                            selected = sel,
                                            accent = mint,
                                            isDark = isDark,
                                            onClick = { selectedCategory = if (sel) null else cat }
                                        )
                                    }
                                }
                                if (uniquePersons.size > 1) {
                                    items(uniquePersons) { person ->
                                        val sel = selectedPerson == person
                                        IncomeCustomFilterPill(
                                            label = person,
                                            selected = sel,
                                            accent = sky,
                                            isDark = isDark,
                                            leadingIcon = Icons.Rounded.Person,
                                            onClick = { selectedPerson = if (sel) null else person }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. BANK STATEMENT INCOME LEDGER (Front and Center!)
            if (displayedIncomes.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = toolbarSurface,
                        border = BorderStroke(0.9.dp, capsuleBorder),
                        shadowElevation = if (isDark) 0.dp else 1.5.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(mint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = mint,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = if (searchQuery.isNotBlank() || selectedCategory != null || selectedPerson != null) {
                                    "Filtreye uygun gelir bulunamadı"
                                } else {
                                    "Bu dönem için gelir kaydı yok"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Maaş, kira veya ek gelir ekleyerek nakit akışınızı takip edin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (onAddIncome != null) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Button(
                                    onClick = onAddIncome,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = mint,
                                        contentColor = if (isDark) Color(0xFF041C13) else Color.White
                                    ),
                                    modifier = Modifier.testTag("empty_add_income_btn")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Gelir Ekle", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                val groupedByMonth = displayedIncomes.groupBy { tx ->
                    val c = Calendar.getInstance().apply {
                        timeInMillis = tx.timestamp
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    c.timeInMillis
                }

                if (sortOption == IncomeSortOption.NEWEST) {
                    groupedByMonth.forEach { (monthMs, monthList) ->
                        val monthTitle = monthYearSdf.format(Date(monthMs)).uppercase(Locale("tr", "TR"))
                        val monthSum = monthList.sumOf { it.amount }
                        item(key = "ledger_$monthMs") {
                            IncomeMonthLedgerCard(
                                headerTitle = monthTitle,
                                headerCountText = "${monthList.size} kayıt",
                                headerTotalText = if (isBalanceHidden) "••••" else "+${format.format(monthSum)}",
                                transactions = monthList,
                                format = format,
                                isBalanceHidden = isBalanceHidden,
                                onEdit = onEditIncome,
                                onDelete = onDeleteIncome,
                                onRepeat = onRepeatIncome
                            )
                        }
                    }
                } else {
                    item(key = "ledger_sorted") {
                        IncomeMonthLedgerCard(
                            headerTitle = "SIRALANMIŞ GELİRLER",
                            headerCountText = "${displayedIncomes.size} kayıt",
                            headerTotalText = if (isBalanceHidden) "••••" else "+${format.format(displayedTotal)}",
                            transactions = displayedIncomes,
                            format = format,
                            isBalanceHidden = isBalanceHidden,
                            onEdit = onEditIncome,
                            onDelete = onDeleteIncome,
                            onRepeat = onRepeatIncome
                        )
                    }
                }
            }

            // 6. UNIFIED COLLAPSIBLE INCOME ANALYTICS DECK (6-Month Trend + Family & Source Breakdown)
            if (sixMonthSeries.any { it.second > 0.0 } || personBreakdown.size >= 2 || categoryBreakdown.isNotEmpty()) {
                item {
                    IncomeAnalyticsDeckCard(
                        series = sixMonthSeries,
                        personBreakdown = personBreakdown,
                        categoryBreakdown = categoryBreakdown,
                        selectedPerson = selectedPerson,
                        selectedCategory = selectedCategory,
                        onTogglePersonFilter = { person ->
                            selectedPerson = if (selectedPerson == person) null else person
                        },
                        onToggleCategoryFilter = { cat ->
                            selectedCategory = if (selectedCategory == cat) null else cat
                        },
                        isBalanceHidden = isBalanceHidden,
                        isExpanded = showAnalyticsDeck,
                        onToggleExpanded = { showAnalyticsDeck = !showAnalyticsDeck },
                        format = format
                    )
                }
            }
        }
    }
}

@Composable
private fun IncomeCustomFilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    isDark: Boolean,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    val bg = when {
        selected -> accent.copy(alpha = if (isDark) 0.22f else 0.14f)
        isDark -> Color(0xFF121826)
        else -> Color.White
    }
    val border = when {
        selected -> accent.copy(alpha = 0.65f)
        isDark -> Color(0xFF222E44)
        else -> Color(0xFFCBD5E1)
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(0.8.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1
            )
        }
    }
}
