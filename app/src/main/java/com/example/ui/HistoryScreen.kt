package com.example.ui

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.data.Transaction
import com.example.data.TransactionType
import com.example.ui.theme.CyberBorderStroke
import com.example.util.PdfExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class HistorySortOption(val label: String) {
    DATE_DESC("En Yeni"),
    DATE_ASC("En Eski"),
    AMOUNT_DESC("En Yüksek"),
    AMOUNT_ASC("En Düşük"),
    CATEGORY_ASC("Kategori A–Z")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    transactions: List<Transaction>,
    onEdit: ((Transaction) -> Unit)? = null,
    onDelete: ((Transaction) -> Unit)? = null,
    onTogglePaid: ((Transaction, Boolean) -> Unit)? = null,
    onRepeat: ((Transaction) -> Unit)? = null,
    isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f
) {
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFDCE4EF)

    var searchQuery by remember { mutableStateOf("") }
    val timeFilters = remember {
        listOf("Bu Ay", "Geçen Ay", "Son 7 Gün", "Son 15 Gün", "Son 3 Ay", "Son 6 Ay", "Bu Yıl", "Gelecek Plan", "Tüm Zamanlar")
    }
    var selectedTimeFilter by remember { mutableStateOf("Bu Ay") }
    var sortOption by remember { mutableStateOf(HistorySortOption.DATE_DESC) }
    var selectedTypeFilter by remember { mutableStateOf("Tümü") }

    val categoryFilters = remember(transactions) {
        listOf("Tüm Kategoriler") + transactions.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }
    var selectedCategoryFilter by remember { mutableStateOf("Tüm Kategoriler") }

    val personFilters = remember(transactions) {
        listOf("Tüm Kişiler") + transactions.mapNotNull { it.person }.filter { it.isNotBlank() }.distinct().sorted()
    }
    var selectedPersonFilter by remember { mutableStateOf("Tüm Kişiler") }

    var activeDetailTx by remember { mutableStateOf<Transaction?>(null) }
    var pendingDeleteTx by remember { mutableStateOf<Transaction?>(null) }
    var showPdfExportDialog by remember { mutableStateOf(false) }
    var pdfTransactionsToExport by remember { mutableStateOf<List<Transaction>>(emptyList()) }
    var pdfTitleToExport by remember { mutableStateOf("") }
    var pdfFileNameToExport by remember { mutableStateOf("") }

    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val coroutineScope = rememberCoroutineScope()
    val pdfExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        PdfExporter.exportToPdf(pdfTransactionsToExport, pdfTitleToExport, out)
                    }
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "PDF başarıyla kaydedildi.", Toast.LENGTH_LONG).show()
                        showPdfNotification(context, uri, pdfFileNameToExport)
                    }
                } catch (_: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "PDF kaydedilirken hata oluştu.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    // Filter by search, time, category, and person first so Type filter chips show accurate live counts
    val baseFiltered = remember(
        transactions,
        searchQuery,
        selectedTimeFilter,
        selectedCategoryFilter,
        selectedPersonFilter
    ) {
        val monthStartCal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val thisMonthStart = monthStartCal.timeInMillis
        val nextMonthStart = (monthStartCal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis
        val prevMonthStart = (monthStartCal.clone() as Calendar).apply { add(Calendar.MONTH, -1) }.timeInMillis
        val threeMonthsStart = (monthStartCal.clone() as Calendar).apply { add(Calendar.MONTH, -2) }.timeInMillis
        val sixMonthsStart = (monthStartCal.clone() as Calendar).apply { add(Calendar.MONTH, -5) }.timeInMillis

        val todayStartCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val tomorrowStart = (todayStartCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
        val last7DaysStart = (todayStartCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -6) }.timeInMillis
        val last15DaysStart = (todayStartCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -14) }.timeInMillis

        val thisYearStart = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val (timeLimit, upperBound) = when (selectedTimeFilter) {
            "Bu Ay" -> thisMonthStart to nextMonthStart
            "Geçen Ay" -> prevMonthStart to thisMonthStart
            "Son 7 Gün" -> last7DaysStart to tomorrowStart
            "Son 15 Gün" -> last15DaysStart to tomorrowStart
            "Son 3 Ay" -> threeMonthsStart to nextMonthStart
            "Son 6 Ay" -> sixMonthsStart to nextMonthStart
            "Bu Yıl" -> thisYearStart to nextMonthStart
            "Gelecek Plan" -> nextMonthStart to Long.MAX_VALUE
            else -> 0L to Long.MAX_VALUE
        }

        transactions.filter { tx ->
            val matchSearch = if (searchQuery.isNotBlank()) {
                tx.title.contains(searchQuery, true) ||
                    (tx.person?.contains(searchQuery, true) ?: false) ||
                    tx.category.contains(searchQuery, true)
            } else true

            val matchTime = tx.timestamp >= timeLimit && tx.timestamp < upperBound
            val matchCategory = selectedCategoryFilter == "Tüm Kategoriler" || tx.category == selectedCategoryFilter
            val matchPerson = selectedPersonFilter == "Tüm Kişiler" || tx.person == selectedPersonFilter
            matchSearch && matchTime && matchCategory && matchPerson
        }
    }

    val typeCounts = remember(baseFiltered) {
        mapOf(
            "Tümü" to baseFiltered.size,
            "Gelir" to baseFiltered.count { it.type == TransactionType.INCOME },
            "Gider" to baseFiltered.count { it.type == TransactionType.EXPENSE },
            "Birikim" to baseFiltered.count { it.type == TransactionType.SAVING },
            "Bekleyen" to baseFiltered.count { it.type == TransactionType.EXPENSE && !it.isPaid }
        )
    }

    val filteredTransactions = remember(baseFiltered, selectedTypeFilter, sortOption) {
        val byType = when (selectedTypeFilter) {
            "Bekleyen" -> baseFiltered.filter { it.type == TransactionType.EXPENSE && !it.isPaid }
            "Gelir" -> baseFiltered.filter { it.type == TransactionType.INCOME }
            "Gider" -> baseFiltered.filter { it.type == TransactionType.EXPENSE }
            "Birikim" -> baseFiltered.filter { it.type == TransactionType.SAVING }
            else -> baseFiltered
        }

        when (sortOption) {
            HistorySortOption.DATE_DESC -> byType.sortedByDescending { it.timestamp }
            HistorySortOption.DATE_ASC -> byType.sortedBy { it.timestamp }
            HistorySortOption.AMOUNT_DESC -> byType.sortedByDescending { it.amount }
            HistorySortOption.AMOUNT_ASC -> byType.sortedBy { it.amount }
            HistorySortOption.CATEGORY_ASC -> byType.sortedBy { it.category.lowercase(Locale("tr")) }
        }
    }

    val totalIncome = remember(filteredTransactions) { filteredTransactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount } }
    val totalExpense = remember(filteredTransactions) { filteredTransactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount } }
    val totalSaving = remember(filteredTransactions) { filteredTransactions.filter { it.type == TransactionType.SAVING }.sumOf { it.amount } }
    val pendingCount = remember(filteredTransactions) { filteredTransactions.count { it.type == TransactionType.EXPENSE && !it.isPaid } }

    val format = remember { com.example.util.FormatUtil.getCurrencyFormat().apply { maximumFractionDigits = 0 } }
    val dayGroupSdf = remember { SimpleDateFormat("dd MMMM yyyy, EEEE", Locale("tr", "TR")) }
    val itemDateSdf = remember { SimpleDateFormat("dd MMM", Locale("tr", "TR")) }

    val isChronological = sortOption == HistorySortOption.DATE_DESC || sortOption == HistorySortOption.DATE_ASC
    val groupedByDay = remember(filteredTransactions, isChronological) {
        if (!isChronological) emptyList() else {
            val todayCal = Calendar.getInstance()
            val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
            filteredTransactions.groupBy { tx ->
                val c = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
                c.get(Calendar.YEAR) to c.get(Calendar.DAY_OF_YEAR)
            }.map { (dayPair, list) ->
                val sampleTs = list.first().timestamp
                val label = when {
                    dayPair.first == todayCal.get(Calendar.YEAR) && dayPair.second == todayCal.get(Calendar.DAY_OF_YEAR) -> "Bugün"
                    dayPair.first == yesterdayCal.get(Calendar.YEAR) && dayPair.second == yesterdayCal.get(Calendar.DAY_OF_YEAR) -> "Dün"
                    else -> dayGroupSdf.format(Date(sampleTs))
                }
                Triple(label, sampleTs, list)
            }
        }
    }

    val hasActiveFilters = searchQuery.isNotBlank() ||
        selectedTypeFilter != "Tümü" ||
        selectedCategoryFilter != "Tüm Kategoriler" ||
        selectedPersonFilter != "Tüm Kişiler"

    val activeFilterSummary = remember(
        searchQuery,
        selectedTypeFilter,
        selectedCategoryFilter,
        selectedPersonFilter,
        filteredTransactions.size
    ) {
        val parts = buildList {
            if (searchQuery.isNotBlank()) add("\"$searchQuery\"")
            if (selectedTypeFilter != "Tümü") add(selectedTypeFilter)
            if (selectedCategoryFilter != "Tüm Kategoriler") add(selectedCategoryFilter)
            if (selectedPersonFilter != "Tüm Kişiler") add(selectedPersonFilter)
        }.joinToString(" · ")
        "$parts (${filteredTransactions.size})"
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
                .testTag("history_screen_list"),
            contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. EXECUTIVE LEDGER HERO CARD (Net Flow + 3 KPIs + PDF Export)
            item(key = "history_hero") {
                HistoryExecutiveHeroCard(
                    periodLabel = selectedTimeFilter,
                    recordCount = filteredTransactions.size,
                    totalIncome = totalIncome,
                    totalExpense = totalExpense,
                    totalSaving = totalSaving,
                    pendingCount = pendingCount,
                    currencyFormat = format,
                    onExportPdf = { showPdfExportDialog = true }
                )
            }

            // 2. STRUCTURED SEARCH + FILTER + SORT DECK
            item(key = "history_filter_deck") {
                HistorySearchAndFilterDeck(
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    selectedTimeFilter = selectedTimeFilter,
                    timeFilters = timeFilters,
                    onSelectTimeFilter = { selectedTimeFilter = it },
                    sortLabel = sortOption.label,
                    isCustomSort = sortOption != HistorySortOption.DATE_DESC,
                    sortOptions = HistorySortOption.entries.map { opt -> opt.label to { sortOption = opt } },
                    selectedCategoryFilter = selectedCategoryFilter,
                    categoryFilters = categoryFilters,
                    onSelectCategoryFilter = { selectedCategoryFilter = it },
                    selectedPersonFilter = selectedPersonFilter,
                    personFilters = personFilters,
                    onSelectPersonFilter = { selectedPersonFilter = it },
                    selectedTypeFilter = selectedTypeFilter,
                    typeCounts = typeCounts,
                    onSelectTypeFilter = { selectedTypeFilter = it },
                    hasActiveFilters = hasActiveFilters,
                    activeFilterSummary = activeFilterSummary,
                    onResetFilters = {
                        searchQuery = ""
                        selectedTypeFilter = "Tümü"
                        selectedCategoryFilter = "Tüm Kategoriler"
                        selectedPersonFilter = "Tüm Kişiler"
                    }
                )
            }

            // 3. DAY-GROUPED OR SORTED LEDGER CARDS
            if (filteredTransactions.isEmpty()) {
                item(key = "history_empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = if (isDark) Color(0xFF141C2B) else Color.White,
                        border = BorderStroke(0.9.dp, borderColor)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.SearchOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = "Kriterlere uygun işlem bulunamadı",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Zaman aralığını veya aktif filtreleri değiştirerek diğer kayıtları görüntüleyebilirsiniz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else if (isChronological) {
                groupedByDay.forEach { (dayLabel, _, dayTxs) ->
                    item(key = "day_group_${dayLabel}_${dayTxs.first().id}") {
                        HistoryDayLedgerCard(
                            dayLabel = dayLabel,
                            dayTransactions = dayTxs,
                            itemDateSdf = itemDateSdf,
                            currencyFormat = format,
                            onSelectTransaction = { activeDetailTx = it },
                            onTogglePaid = onTogglePaid
                        )
                    }
                }
            } else {
                item(key = "history_sorted_flat_group") {
                    HistoryFlatLedgerCard(
                        sortTitle = sortOption.label,
                        transactions = filteredTransactions,
                        itemDateSdf = itemDateSdf,
                        currencyFormat = format,
                        onSelectTransaction = { activeDetailTx = it },
                        onTogglePaid = onTogglePaid
                    )
                }
            }
        }
    }

    // Transaction Detail & Actions Bottom Sheet
    if (activeDetailTx != null) {
        val selectedTx = activeDetailTx!!
        HistoryTransactionDetailSheet(
            tx = selectedTx,
            currencyFormat = format,
            onDismiss = { activeDetailTx = null },
            onTogglePaid = onTogglePaid,
            onRepeat = onRepeat,
            onEdit = onEdit,
            onRequestDelete = { pendingDeleteTx = it }
        )
    }

    // Delete Confirmation Dialog
    if (pendingDeleteTx != null && onDelete != null) {
        val txToDelete = pendingDeleteTx!!
        AlertDialog(
            onDismissRequest = { pendingDeleteTx = null },
            title = { Text("İşlem Silinsin Mi?", fontWeight = FontWeight.Bold) },
            text = { Text("\"${txToDelete.title}\" (${format.format(txToDelete.amount)}) kaydı kalıcı olarak silinecek.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(txToDelete)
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

    // PDF Export Dialog
    if (showPdfExportDialog) {
        PdfExportDialog(
            onDismiss = { showPdfExportDialog = false },
            onExport = { year, month ->
                showPdfExportDialog = false
                val filtered = if (year == null || month == null) {
                    pdfTitleToExport = "Tüm Zamanlar"
                    transactions
                } else {
                    pdfTitleToExport = "${month + 1}.$year"
                    transactions.filter { tx ->
                        val cal = Calendar.getInstance()
                        cal.timeInMillis = tx.timestamp
                        cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == month
                    }
                }
                pdfTransactionsToExport = filtered.sortedByDescending { it.timestamp }
                val fileName = if (year == null) "Islem_Gecmisi_TumZamanlar.pdf" else "Islem_Gecmisi_${month?.plus(1)}_$year.pdf"
                pdfFileNameToExport = fileName
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                pdfExportLauncher.launch(fileName)
            }
        )
    }
}

fun showPdfNotification(context: Context, uri: Uri, fileName: String) {
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val channelId = "pdf_exports"
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(channelId, "PDF Çıktıları", NotificationManager.IMPORTANCE_DEFAULT)
        notificationManager.createNotificationChannel(channel)
    }

    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/pdf")
        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
    }

    val pendingIntent = PendingIntent.getActivity(
        context,
        0,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, channelId)
        .setSmallIcon(android.R.drawable.ic_menu_save)
        .setContentTitle("PDF İndirildi")
        .setContentText("$fileName dosyası hazır. Açmak için dokunun.")
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .build()

    try {
        notificationManager.notify(uri.hashCode(), notification)
    } catch (_: SecurityException) {
    }
}
