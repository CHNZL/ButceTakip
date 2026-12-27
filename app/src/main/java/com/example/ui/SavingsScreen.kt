package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.BankRate
import com.example.data.BesPortfolio
import com.example.data.GoldPrice
import com.example.data.PreferenceManager
import com.example.data.Transaction
import com.example.data.TransactionType
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

data class SavingAssetSummary(
    val category: String,
    val totalQuantity: Double,
    val totalPaid: Double,
    val currentUnitPrice: Double,
    val currentValue: Double,
    val profitLoss: Double,
    val profitLossPercent: Double
)

private enum class SavingSortOption(val label: String) {
    VALUE_DESC("En Değerli"),
    PROFIT_TL_DESC("En Kârlı (₺)"),
    PROFIT_PCT_DESC("En Yüksek (%)"),
    NAME_ASC("Ada Göre")
}

fun getAssetIcon(category: String): ImageVector {
    val clean = category.lowercase(Locale("tr"))
    return when {
        clean.contains("altın") || clean.contains("altin") || clean.contains("24") || clean.contains("22") || clean.contains("bilezik") || clean.contains("xau") -> Icons.Rounded.Savings
        clean.contains("dolar") || clean.contains("usd") || clean.contains("$") -> Icons.Rounded.AttachMoney
        clean.contains("euro") || clean.contains("eur") || clean.contains("€") -> Icons.Rounded.Euro
        clean.contains("borsa") || clean.contains("hisse") || clean.contains("stock") -> Icons.AutoMirrored.Rounded.ShowChart
        clean.contains("fon") -> Icons.Rounded.PieChart
        clean.contains("gümüş") || clean.contains("gumus") || clean.contains("xag") -> Icons.Rounded.Layers
        clean.contains("emeklilik") || clean.contains("bes") -> Icons.Rounded.Shield
        else -> Icons.Rounded.AccountBalance
    }
}

internal fun getAssetAccentColor(category: String, isDark: Boolean): Color {
    val clean = category.lowercase(Locale("tr"))
    return when {
        clean.contains("altın") || clean.contains("altin") || clean.contains("24") || clean.contains("22") || clean.contains("bilezik") || clean.contains("xau") ->
            if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
        clean.contains("dolar") || clean.contains("usd") || clean.contains("$") ->
            if (isDark) CyberNeonMint else Color(0xFF059669)
        clean.contains("euro") || clean.contains("eur") || clean.contains("€") ->
            if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)
        clean.contains("borsa") || clean.contains("hisse") || clean.contains("stock") ->
            if (isDark) CyberNeonCyan else Color(0xFF0284C7)
        clean.contains("fon") ->
            if (isDark) CyberNeonPurple else Color(0xFF7E22CE)
        clean.contains("gümüş") || clean.contains("gumus") || clean.contains("xag") ->
            if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
        clean.contains("emeklilik") || clean.contains("bes") ->
            if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
        else -> if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    }
}

private fun classifyAssetBucket(category: String): String {
    val clean = category.lowercase(Locale("tr"))
    return when {
        clean.contains("altın") || clean.contains("altin") || clean.contains("24") || clean.contains("22") ||
            clean.contains("14") || clean.contains("bilezik") || clean.contains("çeyrek") || clean.contains("ceyrek") ||
            clean.contains("xau") || clean.contains("gümüş") || clean.contains("gumus") || clean.contains("xag") -> "Altın & Emtia"
        clean.contains("dolar") || clean.contains("usd") || clean.contains("$") ||
            clean.contains("euro") || clean.contains("eur") || clean.contains("€") ||
            clean.contains("sterlin") || clean.contains("gbp") || clean.contains("döviz") -> "Döviz"
        else -> "Yatırım"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsScreen(
    transactions: List<Transaction>,
    goldPrices: List<GoldPrice>,
    bankRates: List<BankRate>,
    onAddSaving: (categoryName: String?) -> Unit,
    onDeleteSavingTransaction: (Int) -> Unit,
    preferenceManager: PreferenceManager? = null,
    customPricesTrigger: Long = 0L,
    onUpdateCustomPrice: ((String, Double) -> Unit)? = null,
    ziraatRates: List<BankRate> = emptyList(),
    besPortfolios: List<BesPortfolio> = emptyList(),
    onUpdateBes: ((BesPortfolio) -> Unit)? = null,
    onDeleteBes: ((BesPortfolio) -> Unit)? = null
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current
    val gold = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    val mint = if (isDark) CyberNeonMint else Color(0xFF059669)
    val sky = if (isDark) CyberNeonCyan else Color(0xFF0284C7)
    val teal = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
    val indigo = if (isDark) CyberNeonPurple else Color(0xFF6366F1)
    val borderColor = if (isDark) Color(0xFF222E44) else Color(0xFFCBD5E1)
    val cardBg = if (isDark) Color(0xFF121826) else Color.White

    var isPortfolioHidden by remember { mutableStateOf(false) }
    var isAnalyticsExpanded by remember { mutableStateOf(false) }
    var selectedBucketFilter by remember { mutableStateOf("Tümü") }
    var sortOption by remember { mutableStateOf(SavingSortOption.VALUE_DESC) }
    var showSortMenu by remember { mutableStateOf(false) }
    var editingCategoryPrice by rememberSaveable { mutableStateOf<String?>(null) }
    var newPriceText by rememberSaveable { mutableStateOf("") }
    var showBesDialog by rememberSaveable { mutableStateOf(false) }
    var editingBesId by rememberSaveable { mutableStateOf<Int?>(null) }
    val editingBes = remember(editingBesId, besPortfolios) {
        editingBesId?.let { id -> besPortfolios.find { it.id == id } }
    }
    var pendingDeleteBes by remember { mutableStateOf<BesPortfolio?>(null) }
    var selectedCategoryForDetails by remember { mutableStateOf<String?>(null) }

    val savingTransactions = remember(transactions) {
        transactions.filter { it.type == TransactionType.SAVING }
            .sortedByDescending { it.timestamp }
    }

    val portfolioSnapshot = remember(
        transactions,
        besPortfolios,
        goldPrices,
        bankRates,
        ziraatRates,
        customPricesTrigger
    ) {
        calculatePortfolioSnapshot(
            transactions = transactions,
            besPortfolios = besPortfolios,
            goldPrices = goldPrices,
            bankRates = bankRates,
            ziraatRates = ziraatRates,
            preferenceManager = preferenceManager
        )
    }

    val assetSummaries = portfolioSnapshot.assetSummaries
    val besCalculatedValues = portfolioSnapshot.besCalculatedValues
    val besTotalValue = portfolioSnapshot.besTotalValue
    val totalCurrentValue = portfolioSnapshot.totalCurrentValue
    val totalPaidAll = portfolioSnapshot.totalPaidAll
    val totalProfitLoss = portfolioSnapshot.totalProfitLoss
    val totalProfitLossPercent = portfolioSnapshot.totalProfitLossPercent

    val currencyFormat = remember {
        com.example.util.FormatUtil.getCurrencyFormat().apply { maximumFractionDigits = 0 }
    }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale("tr", "TR")) }
    val shortMonthSdf = remember { SimpleDateFormat("MMM", Locale("tr", "TR")) }

    // This Month Savings Added + 6-Month Contribution Trend
    val thisMonthSaved = remember(savingTransactions) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = (cal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis
        savingTransactions.filter { it.timestamp in start until end }.sumOf { it.amount }
    }

    val sixMonthSavingsSeries = remember(savingTransactions) {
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
            val sum = savingTransactions.filter { it.timestamp in st until en }.sumOf { it.amount }
            shortMonthSdf.format(Date(st)) to sum
        }
    }

    val allocationSegments = remember(assetSummaries, besTotalValue, isDark) {
        buildList {
            assetSummaries.filter { it.currentValue > 0.0 }.forEach {
                add(Triple(it.category, it.currentValue, getAssetAccentColor(it.category, isDark)))
            }
            if (besTotalValue > 0.0) {
                add(Triple("BES", besTotalValue, teal))
            }
        }.sortedByDescending { it.second }.take(5)
    }

    val bucketBreakdown = remember(assetSummaries, besTotalValue, gold, mint, indigo, teal) {
        val buckets = linkedMapOf<String, Double>()
        assetSummaries.forEach { s ->
            val b = classifyAssetBucket(s.category)
            buckets[b] = (buckets[b] ?: 0.0) + s.currentValue
        }
        if (besTotalValue > 0.0) {
            buckets["BES"] = (buckets["BES"] ?: 0.0) + besTotalValue
        }
        buckets.entries
            .filter { it.value > 0.0 }
            .sortedByDescending { it.value }
            .map { (name, value) ->
                val color = when (name) {
                    "Altın & Emtia" -> gold
                    "Döviz" -> mint
                    "BES" -> teal
                    else -> indigo
                }
                Triple(name, value, color)
            }
    }

    val bestPerformer = remember(assetSummaries) {
        assetSummaries.filter { it.totalPaid > 0.0 }.maxByOrNull { it.profitLossPercent }
    }

    val availableFilterPills = remember(assetSummaries, besCalculatedValues, gold, mint, indigo, teal, sky) {
        val goldCount = assetSummaries.count { classifyAssetBucket(it.category) == "Altın & Emtia" }
        val fxCount = assetSummaries.count { classifyAssetBucket(it.category) == "Döviz" }
        val invCount = assetSummaries.count { classifyAssetBucket(it.category) == "Yatırım" }
        val besCount = besCalculatedValues.size
        buildList {
            add(Triple("Tümü", assetSummaries.size + besCount, sky))
            if (goldCount > 0) add(Triple("Altın & Emtia", goldCount, gold))
            if (fxCount > 0) add(Triple("Döviz", fxCount, mint))
            if (invCount > 0) add(Triple("Yatırım", invCount, indigo))
            if (besCount > 0) add(Triple("BES", besCount, teal))
        }
    }

    val displayedAssets = remember(assetSummaries, selectedBucketFilter, sortOption) {
        val filtered = when (selectedBucketFilter) {
            "Tümü" -> assetSummaries
            "BES" -> emptyList()
            else -> assetSummaries.filter { classifyAssetBucket(it.category) == selectedBucketFilter }
        }
        when (sortOption) {
            SavingSortOption.VALUE_DESC -> filtered.sortedByDescending { it.currentValue }
            SavingSortOption.PROFIT_TL_DESC -> filtered.sortedByDescending { it.profitLoss }
            SavingSortOption.PROFIT_PCT_DESC -> filtered.sortedByDescending { it.profitLossPercent }
            SavingSortOption.NAME_ASC -> filtered.sortedBy { it.category.lowercase(Locale("tr")) }
        }
    }

    val showBesSection = selectedBucketFilter == "Tümü" || selectedBucketFilter == "BES"

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 12.dp)
                .testTag("savings_screen_root"),
            contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. EXECUTIVE PRIVATE WEALTH HERO CARD
            item(key = "portfolio_hero") {
                PortfolioExecutiveHeroCard(
                    totalCurrentValue = totalCurrentValue,
                    totalPaidAll = totalPaidAll,
                    totalProfitLoss = totalProfitLoss,
                    totalProfitLossPercent = totalProfitLossPercent,
                    thisMonthSaved = thisMonthSaved,
                    totalItemCount = assetSummaries.size + besPortfolios.size,
                    allocationSegments = allocationSegments,
                    isHidden = isPortfolioHidden,
                    onToggleVisibility = { isPortfolioHidden = !isPortfolioHidden },
                    currencyFormat = currencyFormat
                )
            }

            // 2. WEALTH COMMAND BAR (+ Birikim Ekle | + BES Ekle | Sırala)
            item(key = "portfolio_command_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAddSaving(null)
                        },
                        shape = RoundedCornerShape(13.dp),
                        color = gold,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("add_new_asset_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Birikim Ekle",
                                tint = Color(0xFF1A1204),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Birikim Ekle",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1A1204),
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            editingBesId = null
                            showBesDialog = true
                        },
                        shape = RoundedCornerShape(13.dp),
                        color = teal.copy(alpha = if (isDark) 0.16f else 0.11f),
                        border = BorderStroke(0.9.dp, teal.copy(alpha = 0.42f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("add_bes_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "BES Ekle",
                                tint = teal,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "BES Ekle",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = teal,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }

                    Box {
                        Surface(
                            onClick = { showSortMenu = true },
                            shape = RoundedCornerShape(13.dp),
                            color = if (sortOption != SavingSortOption.VALUE_DESC) sky.copy(alpha = 0.16f) else cardBg,
                            border = BorderStroke(0.9.dp, if (sortOption != SavingSortOption.VALUE_DESC) sky.copy(alpha = 0.45f) else borderColor),
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("savings_sort_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = "Varlıkları Sırala",
                                    tint = if (sortOption != SavingSortOption.VALUE_DESC) sky else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            SavingSortOption.entries.forEach { option ->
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

            // 3. COLLAPSIBLE PORTFOLIO ANALYTICS DECK
            if (bucketBreakdown.isNotEmpty() || sixMonthSavingsSeries.any { it.second > 0.0 }) {
                item(key = "portfolio_analytics") {
                    PortfolioAnalyticsDeckCard(
                        bucketBreakdown = bucketBreakdown,
                        totalPortfolioValue = totalCurrentValue,
                        bestPerformer = bestPerformer,
                        sixMonthSavingsSeries = sixMonthSavingsSeries,
                        isHidden = isPortfolioHidden,
                        isExpanded = isAnalyticsExpanded,
                        onToggleExpanded = { isAnalyticsExpanded = !isAnalyticsExpanded },
                        currencyFormat = currencyFormat
                    )
                }
            }

            // 4. ASSET CLASS FILTER PILLS (shown when 2+ classes exist)
            if (availableFilterPills.size >= 3) {
                item(key = "portfolio_filters") {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        items(availableFilterPills, key = { it.first }) { (key, count, pillAccent) ->
                            val isSelected = selectedBucketFilter == key
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedBucketFilter = key
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) pillAccent.copy(alpha = if (isDark) 0.22f else 0.15f) else cardBg,
                                border = BorderStroke(
                                    width = if (isSelected) 1.1.dp else 0.8.dp,
                                    color = if (isSelected) pillAccent else borderColor
                                ),
                                modifier = Modifier.testTag("savings_filter_$key")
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
                }
            }

            // 5. VARLIK PORTFÖYÜ LEDGER CARD
            if (selectedBucketFilter != "BES") {
                item(key = "section_assets") {
                    if (displayedAssets.isEmpty()) {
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
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(gold.copy(alpha = if (isDark) 0.16f else 0.11f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Savings,
                                        contentDescription = null,
                                        tint = gold,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Text(
                                    text = "Henüz birikim varlığı eklenmedi",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Altın, döviz, hisse veya fon birikimlerini ekleyerek canlı piyasa değerini ve net kârını takip et.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        AssetPortfolioLedgerCard(
                            assetSummaries = displayedAssets,
                            totalPortfolioValue = totalCurrentValue,
                            goldPrices = goldPrices,
                            bankRates = bankRates,
                            ziraatRates = ziraatRates,
                            preferenceManager = preferenceManager,
                            currencyFormat = currencyFormat,
                            isHidden = isPortfolioHidden,
                            onQuickAdd = { cat -> onAddSaving(cat) },
                            onEditPrice = { summary ->
                                editingCategoryPrice = summary.category
                                newPriceText = if (summary.currentUnitPrice > 0.0) {
                                    com.example.util.formatDoubleForInput(summary.currentUnitPrice)
                                } else ""
                            },
                            onOpenDetails = { cat -> selectedCategoryForDetails = cat }
                        )
                    }
                }
            }

            // 6. BİREYSEL EMEKLİLİK (BES) LEDGER CARD
            if (showBesSection) {
                item(key = "section_bes") {
                    BesPortfolioLedgerCard(
                        besCalculatedValues = besCalculatedValues,
                        besTotalValue = besTotalValue,
                        currencyFormat = currencyFormat,
                        isHidden = isPortfolioHidden,
                        onAddBes = {
                            editingBesId = null
                            showBesDialog = true
                        },
                        onEditBes = { bes ->
                            editingBesId = bes.id
                            showBesDialog = true
                        },
                        onDeleteBes = { bes -> pendingDeleteBes = bes }
                    )
                }
            }
        }
    }

    // 1. Asset Transactions Detail Sheet
    if (selectedCategoryForDetails != null) {
        val cat = selectedCategoryForDetails!!
        val catTransactions = savingTransactions.filter { it.category == cat }
        val catSummary = assetSummaries.find { it.category == cat }

        AssetTransactionsSheet(
            category = cat,
            summary = catSummary,
            transactions = catTransactions,
            goldPrices = goldPrices,
            bankRates = bankRates,
            ziraatRates = ziraatRates,
            preferenceManager = preferenceManager,
            dateFormat = dateFormat,
            currencyFormat = currencyFormat,
            onDismiss = { selectedCategoryForDetails = null },
            onAddTransaction = { categoryName ->
                selectedCategoryForDetails = null
                onAddSaving(categoryName)
            },
            onDeleteTransaction = { id -> onDeleteSavingTransaction(id) }
        )
    }

    // 2. BES Dialog
    if (showBesDialog) {
        BesDialog(
            besPortfolio = editingBes,
            onDismiss = { showBesDialog = false },
            onSave = {
                onUpdateBes?.invoke(it)
                showBesDialog = false
            }
        )
    }

    // 3. BES Delete Confirmation
    if (pendingDeleteBes != null && onDeleteBes != null) {
        val besToDelete = pendingDeleteBes!!
        AlertDialog(
            onDismissRequest = { pendingDeleteBes = null },
            title = { Text("BES Kaydı Silinsin Mi?", fontWeight = FontWeight.Bold) },
            text = { Text("\"${besToDelete.holderName.ifBlank { "Bireysel Emeklilik" }}\" portföy kaydı silinecek.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBes(besToDelete)
                        pendingDeleteBes = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBes = null }) { Text("İptal") }
            }
        )
    }

    // 4. Custom Unit Price Dialog
    if (editingCategoryPrice != null) {
        val catName = editingCategoryPrice!!
        AlertDialog(
            onDismissRequest = { /* İstem dışı kapanmayı engelle */ },
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            title = { Text("$catName Birim Fiyatı", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "1 gram veya 1 adet için güncel piyasa fiyatını girin (₺):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = newPriceText,
                        onValueChange = { newPriceText = com.example.util.formatInputAmount(it) },
                        placeholder = { Text("Örn: 2450,50") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_price_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = com.example.util.parseFormattedAmount(newPriceText)
                        if (parsed != null && parsed >= 0.0) {
                            onUpdateCustomPrice?.invoke(catName, parsed)
                        }
                        editingCategoryPrice = null
                    }
                ) { Text("Güncelle") }
            },
            dismissButton = {
                TextButton(onClick = { editingCategoryPrice = null }) { Text("İptal") }
            }
        )
    }
}

fun isEditableCategory(category: String, preferenceManager: PreferenceManager? = null): Boolean {
    val clean = category.trim().lowercase()
    val isDefault = clean.contains("bireysel") || clean.contains("emeklilik") || clean == "set" || clean.startsWith("set") || clean.endsWith("set")
    if (isDefault) return true
    if (preferenceManager != null) {
        val match = preferenceManager.getMarketMatch(category)
        if (match == "manual") return true
    }
    return false
}

/**
 * Resolves current market price for well-known categories from Sivas Kuyumder or BankRates.
 */
fun resolveCurrentUnitPrice(
    category: String,
    goldPrices: List<GoldPrice>,
    bankRates: List<BankRate>,
    preferenceManager: PreferenceManager? = null,
    ziraatRates: List<BankRate> = emptyList(),
    besPortfolio: BesPortfolio? = null,
    onUpdateBes: ((BesPortfolio) -> Unit)? = null
): Double? {
    val cleanCatLower = category.trim().lowercase(Locale("tr", "TR"))
    val cleanCatRoot = category.trim().lowercase(Locale.ROOT)

    fun parseVal(s: String?): Double? {
        if (s == null || s.isBlank() || s == "-") return null
        return com.example.util.parseFormattedAmount(s)?.takeIf { it > 0.0 }
    }

    val marketMatch = preferenceManager?.getMarketMatch(category)
    if (marketMatch == "manual") {
        val customPrice = preferenceManager.getCustomPrice(category)
        if (customPrice != null) return customPrice
    } else if (marketMatch != null) {
        if (marketMatch.startsWith("yk_")) {
            val code = marketMatch.removePrefix("yk_")
            val br = bankRates.find { it.code == code }
            br?.let { parseVal(it.buy) ?: parseVal(it.sell) }?.let { return it }
        } else if (marketMatch.startsWith("zr_")) {
            val code = marketMatch.removePrefix("zr_")
            val br = ziraatRates.find { it.code == code }
            br?.let { parseVal(it.buy) ?: parseVal(it.sell) }?.let { return it }
        } else if (marketMatch.startsWith("gp_")) {
            val name = marketMatch.removePrefix("gp_")
            val gp = goldPrices.find { it.name.trim().lowercase() == name.lowercase() || it.name.trim() == name }
            gp?.let { parseVal(it.buy) ?: parseVal(it.sell) }?.let { return it }
        }
    } else {
        if (isEditableCategory(category, preferenceManager)) {
            val customPrice = preferenceManager?.getCustomPrice(category)
            if (customPrice != null) return customPrice
        }
    }

    fun matches(vararg keywords: String): Boolean {
        return keywords.any { kw -> cleanCatLower.contains(kw) || cleanCatRoot.contains(kw) }
    }

    when {
        matches("bilezik", "bılezık") -> {
            val gp = goldPrices.find { it.name.contains("BİLEZİK", ignoreCase = true) }
            gp?.let { parseVal(it.buy) ?: parseVal(it.sell) }?.let { return it }
        }
        matches("22 ayar gram", "22 ayar") || (matches("22") && matches("gram")) -> {
            val gp = goldPrices.find { it.name.trim() == "22 AYAR GRAM ALTIN" }
            gp?.let { parseVal(it.buy) ?: parseVal(it.sell) }?.let { return it }
        }
        matches("24 ayar gram", "24 ayar") || (matches("24") && matches("gram")) -> {
            val gp = goldPrices.find { it.name.trim() == "24 AYAR GRAM ALTIN" }
            gp?.let { parseVal(it.buy) ?: parseVal(it.sell) }?.let { return it }
        }
        matches("yapı", "yapi", "yk", "kredi", "xau") -> {
            val br = bankRates.find { it.code == "XAU" }
            br?.let { parseVal(it.buy) ?: parseVal(it.sell) }?.let { return it }
        }
        matches("altın", "altin") -> {
            val gp24 = goldPrices.find { it.name.contains("24 AYAR", ignoreCase = true) }
            val xau = bankRates.find { it.code == "XAU" }
            val val24 = gp24?.let { parseVal(it.buy) ?: parseVal(it.sell) }
            val valXau = xau?.let { parseVal(it.buy) ?: parseVal(it.sell) }
            val24?.let { return it } ?: valXau?.let { return it }
        }
        matches("dolar", "usd", "$") -> {
            val br = bankRates.find { it.code == "USD" }
            br?.let { parseVal(it.buy) ?: parseVal(it.sell) }?.let { return it }
        }
        matches("euro", "eur", "€") -> {
            val br = bankRates.find { it.code == "EUR" }
            br?.let { parseVal(it.buy) ?: parseVal(it.sell) }?.let { return it }
        }
    }
    return null
}
