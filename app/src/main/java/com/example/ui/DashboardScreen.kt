package com.example.ui

import com.example.updater.AppUpdater
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.AccountCircle

import android.widget.Toast
import kotlinx.coroutines.launch
import com.example.BuildConfig
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Transaction
import com.example.data.TransactionType
import com.example.viewmodel.BudgetViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.foundation.BorderStroke
import com.example.ui.theme.LocalAppThemeColors
import coil.compose.AsyncImage
import com.example.viewmodel.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: BudgetViewModel,
    authViewModel: AuthViewModel? = null,
    externalOpenAddTrigger: Int = 0,
    onSignOut: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val authState by (authViewModel?.authState ?: kotlinx.coroutines.flow.MutableStateFlow(com.example.viewmodel.AuthState.Idle)).collectAsStateWithLifecycle()
    val currentUserId by viewModel.currentUserId.collectAsStateWithLifecycle()
    val goldPrices by viewModel.goldPrices.collectAsStateWithLifecycle()
    val bankRates by viewModel.bankRates.collectAsStateWithLifecycle()
    val ziraatRates by viewModel.ziraatRates.collectAsStateWithLifecycle()
    val isFetchingGold by viewModel.isFetchingGold.collectAsStateWithLifecycle()
    val lastGoldUpdate by viewModel.lastGoldUpdate.collectAsStateWithLifecycle()
    val isFetchingBank by viewModel.isFetchingBankRates.collectAsStateWithLifecycle()
    val lastBankUpdate by viewModel.lastBankRateUpdate.collectAsStateWithLifecycle()
    val isFetchingZiraat by viewModel.isFetchingZiraatRates.collectAsStateWithLifecycle()
    val lastZiraatUpdate by viewModel.lastZiraatRateUpdate.collectAsStateWithLifecycle()
    val customPricesTrigger by viewModel.customPricesRefreshTrigger.collectAsStateWithLifecycle()
    val marketScheduleConfig by viewModel.marketScheduleConfig.collectAsStateWithLifecycle()
    val marketPriceAlarms by viewModel.marketPriceAlarms.collectAsStateWithLifecycle()
    val monthlyPaymentRules by viewModel.monthlyPaymentRules.collectAsStateWithLifecycle()
    val remindMissingMonthlyPayments by viewModel.remindMissingMonthlyPayments.collectAsStateWithLifecycle()
    val categoryBudgetLimits by viewModel.categoryBudgetLimits.collectAsStateWithLifecycle()
    val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val persons by viewModel.persons.collectAsStateWithLifecycle()
    val lastCloudSyncAt by viewModel.lastCloudSyncAt.collectAsStateWithLifecycle()
    val isSyncingCloud by viewModel.isSyncingCloud.collectAsStateWithLifecycle()
    val lastCloudSyncError by viewModel.lastCloudSyncError.collectAsStateWithLifecycle()
    val homeTickerAssetKeys by viewModel.homeTickerAssetKeys.collectAsStateWithLifecycle()
    val isHomeTickerCustomized by viewModel.isHomeTickerCustomized.collectAsStateWithLifecycle()

    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var initialSavingCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var initialQuickType by rememberSaveable { mutableStateOf<TransactionType?>(null) }
    var initialQuickAmount by rememberSaveable { mutableStateOf<Double?>(null) }
    var initialQuickPerson by rememberSaveable { mutableStateOf<String?>(null) }
    var editingTransactionId by rememberSaveable { mutableStateOf<Int?>(null) }
    var editingTransactionFallback by remember { mutableStateOf<Transaction?>(null) }
    val editingTransaction = remember(editingTransactionId, uiState.transactions, editingTransactionFallback) {
        editingTransactionId?.let { id ->
            uiState.transactions.firstOrNull { it.id == id } ?: editingTransactionFallback?.takeIf { it.id == id }
        }
    }
    var showAddGoalDialog by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var movementsSubTab by rememberSaveable { mutableIntStateOf(0) }
    var previousMainTab by rememberSaveable { mutableIntStateOf(0) }
    var showProfileMenu by remember { mutableStateOf(false) }
    var lastConsumedWidgetAddTrigger by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(externalOpenAddTrigger) {
        if (externalOpenAddTrigger > lastConsumedWidgetAddTrigger) {
            lastConsumedWidgetAddTrigger = externalOpenAddTrigger
            editingTransactionId = null
            editingTransactionFallback = null
            initialSavingCategory = null
            initialQuickAmount = null
            initialQuickPerson = null
            initialQuickType = TransactionType.EXPENSE
            showAddDialog = true
        }
    }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = if (selectedTab in listOf(4, 5, 6)) previousMainTab.coerceIn(0, 3) else 0
    }
    val appThemeColors = LocalAppThemeColors.current

    LaunchedEffect(authState) {
        if (authState is com.example.viewmodel.AuthState.Authenticated) {
            val user = authState as com.example.viewmodel.AuthState.Authenticated
            viewModel.preferenceManager.userName = user.userName
            if (user.profilePictureUrl != null) {
                viewModel.preferenceManager.profilePicUrl = user.profilePictureUrl
            }
            viewModel.login(user.userEmail)
        }
    }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(currentUserId) {
        if (currentUserId.isNotBlank() && currentUserId != "offline_user" && !com.example.data.CloudSyncManager.isFirebaseSignedIn()) {
            val activityContext = context.findActivity() ?: context
            authViewModel?.ensureFirebaseSessionSilently(activityContext)
        }
    }
    val appUpdater = remember { AppUpdater(context) }
    var updateDialogState by remember { mutableStateOf<UpdateDialogState?>(null) }

    val isDark = viewModel.darkThemeEnabled.collectAsStateWithLifecycle().value
    val mainBgColor = MaterialTheme.colorScheme.background
    val primaryBtnColor = MaterialTheme.colorScheme.primary
    val secondaryContainerColor = MaterialTheme.colorScheme.secondaryContainer
    val onSecondaryContainerColor = MaterialTheme.colorScheme.onSecondaryContainer

    val savedPicUrl = viewModel.preferenceManager.profilePicUrl
    val savedName = viewModel.preferenceManager.userName.takeIf { it.isNotBlank() } ?: "Gizli Kullanici"

    val currentMonthEndAnchor = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val pendingBillsCount = remember(uiState.transactions, currentMonthEndAnchor) {
        uiState.transactions.count {
            it.type == TransactionType.EXPENSE && !it.isPaid && it.timestamp < currentMonthEndAnchor
        }
    }

    Scaffold(
        containerColor = mainBgColor,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (selectedTab in listOf(4, 5, 6)) {
                        IconButton(
                            onClick = { selectedTab = previousMainTab.coerceIn(0, 3) },
                            modifier = Modifier.testTag("top_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Geri",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (selectedTab !in listOf(4, 5, 6)) {
                            val isOnlineDot = (authState is com.example.viewmodel.AuthState.Authenticated) ||
                                (currentUserId.isNotBlank() && currentUserId != "offline_user")
                            IconButton(
                                onClick = { showProfileMenu = true },
                                modifier = Modifier.testTag("profile_avatar_button")
                            ) {
                                Box(modifier = Modifier.size(38.dp)) {
                                    Surface(
                                        shape = CircleShape,
                                        color = secondaryContainerColor,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (isDark) Color(0xFF28354D) else Color(0xFFCBD5E1)
                                        ),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            val resolvedPicUrl = (authState as? com.example.viewmodel.AuthState.Authenticated)?.profilePictureUrl
                                                ?: savedPicUrl.takeIf { it.isNotBlank() }
                                            if (resolvedPicUrl != null) {
                                                AsyncImage(
                                                    model = resolvedPicUrl,
                                                    contentDescription = "Profil Menüsünü Aç",
                                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                                )
                                            } else {
                                                val initialChar = when {
                                                    authState is com.example.viewmodel.AuthState.Authenticated ->
                                                        (authState as com.example.viewmodel.AuthState.Authenticated).userName
                                                    savedName != "Gizli Kullanici" -> savedName
                                                    currentUserId.isNotBlank() -> currentUserId
                                                    else -> "C"
                                                }.trim().take(1).uppercase()
                                                Text(
                                                    text = initialChar,
                                                    fontWeight = FontWeight.Bold,
                                                    color = onSecondaryContainerColor
                                                )
                                            }
                                        }
                                    }
                                    if (isOnlineDot) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(mainBgColor)
                                                .padding(1.8.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF10B981))
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Column {
                            val greetingName = if (savedName != "Gizli Kullanici" && savedName.isNotBlank()) savedName.split(" ").first() else "Cihan"
                            Text(
                                text = when (selectedTab) {
                                    0 -> "Merhaba, $greetingName"
                                    1 -> "Hareketler"
                                    2 -> "Birikim & Portföy"
                                    3 -> "Analiz"
                                    4 -> "Ayarlar"
                                    5 -> "Hesaplayıcı"
                                    6 -> "Konut Kredisi"
                                    else -> "Ayarlar"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (selectedTab == 0) {
                                val dateFormat = remember { SimpleDateFormat("d MMMM EEEE", Locale("tr", "TR")) }
                                Text(
                                    text = dateFormat.format(Date()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                },
                actions = {
                    val isDarkMode by viewModel.darkThemeEnabled.collectAsStateWithLifecycle()
                    if (selectedTab != 4) {
                        IconButton(
                            onClick = {
                                if (selectedTab <= 3) previousMainTab = selectedTab
                                selectedTab = 4
                            },
                            modifier = Modifier.testTag("top_settings_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isDarkMode) Color(0xFF182030) else Color(0xFFEEF2F7),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Ayarlar",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                    IconButton(
                        onClick = { viewModel.toggleDarkTheme(!isDarkMode) },
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .testTag("theme_mode_toggle")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isDarkMode) Color(0xFF182030) else Color(0xFFEEF2F7),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = if (isDarkMode) "Açık Temaya Geç" else "Koyu Temaya Geç",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        bottomBar = {
            if (selectedTab <= 3) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                    color = appThemeColors.navBarContainer,
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF1E283E).copy(alpha = 0.7f) else Color(0xFFE2E8F0))
                ) {
                    NavigationBar(
                        containerColor = Color.Transparent,
                        contentColor = appThemeColors.navBarUnselected,
                        tonalElevation = 0.dp
                    ) {
                        val navColors = NavigationBarItemDefaults.colors(
                            selectedIconColor = appThemeColors.navBarSelectedText,
                            selectedTextColor = if (isDark) appThemeColors.accentColor else MaterialTheme.colorScheme.primary,
                            indicatorColor = appThemeColors.navBarIndicator,
                            unselectedIconColor = appThemeColors.navBarUnselected,
                            unselectedTextColor = appThemeColors.navBarUnselected
                        )

                        NavigationBarItem(
                            icon = { Icon(Icons.Rounded.Home, contentDescription = "Anasayfa") },
                            label = { Text("Anasayfa", maxLines = 1, softWrap = false, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            alwaysShowLabel = true,
                            colors = navColors,
                            modifier = Modifier.testTag("nav_tab_home")
                        )
                        NavigationBarItem(
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (pendingBillsCount > 0) {
                                            Badge(
                                                containerColor = Color(0xFFE11D48),
                                                contentColor = Color.White
                                            ) {
                                                Text(
                                                    text = if (pendingBillsCount > 9) "9+" else pendingBillsCount.toString(),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.ReceiptLong, contentDescription = "Hareketler")
                                }
                            },
                            label = { Text("Hareketler", maxLines = 1, softWrap = false, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            alwaysShowLabel = true,
                            colors = navColors,
                            modifier = Modifier.testTag("nav_tab_movements")
                        )
                        NavigationBarItem(
                            icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = "Birikim") },
                            label = { Text("Birikim", maxLines = 1, softWrap = false, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            alwaysShowLabel = true,
                            colors = navColors,
                            modifier = Modifier.testTag("nav_tab_savings")
                        )
                        NavigationBarItem(
                            icon = { Icon(Icons.Rounded.PieChart, contentDescription = "Analiz") },
                            label = { Text("Analiz", maxLines = 1, softWrap = false, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            alwaysShowLabel = true,
                            colors = navColors,
                            modifier = Modifier.testTag("nav_tab_analytics")
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (selectedTab in 0..2) {
                val fabLabel = when (selectedTab) {
                    1 -> when (movementsSubTab) {
                        0 -> "Ödeme Ekle"
                        1 -> "Gelir Ekle"
                        else -> "İşlem Ekle"
                    }
                    2 -> "Birikim Ekle"
                    else -> "İşlem Ekle"
                }
                ExtendedFloatingActionButton(
                    onClick = {
                        editingTransactionId = null
                        editingTransactionFallback = null
                        initialSavingCategory = null
                        initialQuickAmount = null
                        initialQuickPerson = null
                        initialQuickType = null
                        showAddDialog = true
                    },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = fabLabel) },
                    text = { Text(fabLabel, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("add_transaction_fab"),
                    containerColor = primaryBtnColor,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp)
                )
            }
        }
    ) { innerPadding ->
        if (selectedTab == 0) {
            var isBalanceHidden by remember { mutableStateOf(false) }
            var showMarketSheet by remember { mutableStateOf(false) }

            val monthTitleSdf = remember { SimpleDateFormat("MMMM yyyy", Locale("tr", "TR")) }
            val currentMonthLabel = remember { monthTitleSdf.format(Date()).uppercase(Locale("tr", "TR")) }

            val timeAnchors = remember {
                val calStart = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val startMs = calStart.timeInMillis

                val maxDay = calStart.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
                val todayCal = Calendar.getInstance()
                val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)
                val remDays = (maxDay - todayDay + 1).coerceAtLeast(1)

                todayCal.apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val todayStartMs = todayCal.timeInMillis

                val todayEndCal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }
                val todayEndMs = todayEndCal.timeInMillis

                val calEnd = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }
                val endMs = calEnd.timeInMillis
                listOf(startMs, todayStartMs, endMs, remDays.toLong(), todayDay.toLong(), maxDay.toLong(), todayEndMs)
            }
            val currentMonthStart = timeAnchors[0]
            val todayStart = timeAnchors[1]
            val currentMonthEnd = timeAnchors[2]
            val remainingDaysInMonth = timeAnchors[3].toInt()
            val elapsedMonthFraction = (timeAnchors[4].toFloat() / timeAnchors[5].toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
            val todayEnd = timeAnchors[6]

            val thisMonthTxs = remember(uiState.transactions, currentMonthStart, currentMonthEnd) {
                uiState.transactions.filter { it.timestamp in currentMonthStart..currentMonthEnd }
            }
            val pastUnpaidTxs = remember(uiState.transactions, currentMonthStart) {
                uiState.transactions.filter {
                    it.timestamp < currentMonthStart && it.type == TransactionType.EXPENSE && !it.isPaid
                }
            }
            val upcoming = remember(uiState.transactions, currentMonthEnd) {
                uiState.transactions
                    .filter { it.type == TransactionType.EXPENSE && !it.isPaid && it.timestamp <= currentMonthEnd }
                    .sortedBy { it.timestamp }
                    .take(4)
            }
            // Only realized (completed) income, expense, and saving transactions — never pending or future scheduled items
            val recentActivity = remember(uiState.transactions, todayEnd) {
                uiState.transactions
                    .filter { tx ->
                        when (tx.type) {
                            TransactionType.EXPENSE -> tx.isPaid
                            TransactionType.INCOME -> tx.timestamp <= todayEnd
                            TransactionType.SAVING -> tx.timestamp <= todayEnd
                        }
                    }
                    .sortedWith(
                        compareByDescending<Transaction> { minOf(it.timestamp, todayEnd) }
                            .thenByDescending { it.id }
                    )
                    .take(5)
            }

            val cmIncome = remember(thisMonthTxs) {
                thisMonthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
            }
            val cmExpense = remember(thisMonthTxs, pastUnpaidTxs) {
                thisMonthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount } +
                    pastUnpaidTxs.sumOf { it.amount }
            }
            val cmSaving = remember(thisMonthTxs) {
                thisMonthTxs.filter { it.type == TransactionType.SAVING }.sumOf { it.amount }
            }
            val cmBalance = cmIncome - cmExpense - cmSaving

            val portfolioSnapshot = remember(
                uiState.transactions,
                uiState.besPortfolios,
                goldPrices,
                bankRates,
                ziraatRates,
                customPricesTrigger
            ) {
                calculatePortfolioSnapshot(
                    transactions = uiState.transactions,
                    besPortfolios = uiState.besPortfolios,
                    goldPrices = goldPrices,
                    bankRates = bankRates,
                    ziraatRates = ziraatRates,
                    preferenceManager = viewModel.preferenceManager
                )
            }
            val portfolioValue = portfolioSnapshot.totalCurrentValue
            val portfolioCost = portfolioSnapshot.totalPaidAll
            val besTotal = portfolioSnapshot.besTotalValue
            val investRatio = if (cmIncome > 0) ((cmSaving / cmIncome) * 100).toInt().coerceIn(0, 100) else 0
            val budgetAlerts = remember(categoryBudgetLimits, uiState.transactions) {
                com.example.data.CategoryBudgetEvaluator.evaluateCurrentMonth(
                    limits = categoryBudgetLimits,
                    transactions = uiState.transactions
                ).filter { it.status != com.example.data.BudgetLimitStatus.SAFE }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Private Wealth Executive Metallic Hero Card
                item {
                    HomeWealthHeroCard(
                        monthLabel = currentMonthLabel,
                        balance = cmBalance,
                        income = cmIncome,
                        expense = cmExpense,
                        saving = cmSaving,
                        elapsedMonthFraction = elapsedMonthFraction,
                        remainingDaysInMonth = remainingDaysInMonth,
                        isBalanceHidden = isBalanceHidden,
                        onToggleVisibility = { isBalanceHidden = !isBalanceHidden },
                        onOpenIncomes = {
                            movementsSubTab = 1
                            selectedTab = 1
                        },
                        onOpenPayments = {
                            movementsSubTab = 0
                            selectedTab = 1
                        },
                        onOpenSavings = { selectedTab = 2 },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }

                // 2. Missing Expected Monthly Payments Alert with 1-Tap Quick Entry
                val missingMonthlyNow = com.example.data.MonthlyPaymentEvaluator.getMissingDueNow(
                    rules = monthlyPaymentRules,
                    transactions = uiState.transactions
                )
                if (missingMonthlyNow.isNotEmpty()) {
                    item(key = "home_missing_monthly_banner") {
                        HomeMissingPaymentsBanner(
                            missingItems = missingMonthlyNow,
                            onOpenPayments = {
                                movementsSubTab = 0
                                selectedTab = 1
                            },
                            onQuickEnterFirst = { item ->
                                editingTransactionId = null
                                editingTransactionFallback = null
                                initialQuickType = TransactionType.EXPENSE
                                initialSavingCategory = item.categoryName
                                initialQuickAmount = item.suggestedAmount
                                initialQuickPerson = item.suggestedPerson
                                showAddDialog = true
                            },
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }

                // 2B. Smart Monthly Category Budget Limit Alerts (only when >= 75% used)
                if (budgetAlerts.isNotEmpty()) {
                    item(key = "home_budget_alert_banner") {
                        HomeBudgetAlertBanner(
                            alerts = budgetAlerts,
                            isBalanceHidden = isBalanceHidden,
                            onOpenAnalytics = { selectedTab = 3 },
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }

                // 3. Action-Priority Bills Panel with Calendar Badges & 1-Tap Pay
                item {
                    HomeActionBillsCard(
                        upcomingBills = upcoming,
                        todayStartMillis = todayStart,
                        isBalanceHidden = isBalanceHidden,
                        onTogglePaid = { tx, isPaid -> viewModel.toggleTransactionPaid(tx, isPaid) },
                        onOpenAllPayments = {
                            movementsSubTab = 0
                            selectedTab = 1
                        },
                        onEditBill = { tx ->
                            editingTransactionId = tx.id
                            editingTransactionFallback = tx
                            showAddDialog = true
                        },
                        onAddExpense = {
                            editingTransactionId = null
                            editingTransactionFallback = null
                            initialQuickType = TransactionType.EXPENSE
                            showAddDialog = true
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }

                // 4. High-Contrast Customizable Live Market Terminal Strip
                item {
                    val activeMarketAlerts = marketPriceAlarms.count { it.isEnabled } + if (marketScheduleConfig.enabled) 1 else 0
                    HomeLiveTickerStrip(
                        goldPrices = goldPrices,
                        bankRates = bankRates,
                        ziraatRates = ziraatRates,
                        selectedTickerKeys = homeTickerAssetKeys,
                        isFetching = isFetchingGold || isFetchingBank || isFetchingZiraat,
                        activeAlertsCount = activeMarketAlerts,
                        onOpenMarketSheet = { showMarketSheet = true },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }

                // 5. Equal-Height Bento Wealth Row: Savings Discipline & Live Portfolio
                item {
                    HomeFamilyHealthRow(
                        savingRatioPct = investRatio,
                        monthlySavingAmount = cmSaving,
                        portfolioValue = portfolioValue,
                        portfolioCost = portfolioCost,
                        besTotal = besTotal,
                        isBalanceHidden = isBalanceHidden,
                        onOpenSavings = { selectedTab = 2 },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }

                // 6. Compact Recent Transactions Ledger with Tap-to-Edit
                if (recentActivity.isNotEmpty()) {
                    item {
                        HomeRecentLedgerCard(
                            transactions = recentActivity,
                            isBalanceHidden = isBalanceHidden,
                            onOpenHistory = {
                                movementsSubTab = 2
                                selectedTab = 1
                            },
                            onEditTransaction = { tx ->
                                editingTransactionId = tx.id
                                editingTransactionFallback = tx
                                showAddDialog = true
                            },
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
            }

            if (showMarketSheet) {
                HomeMarketBottomSheet(
                    goldPrices = goldPrices,
                    isFetchingGold = isFetchingGold,
                    lastGoldUpdate = lastGoldUpdate,
                    onRefreshGold = { viewModel.fetchGoldPrices() },
                    bankRates = bankRates,
                    isFetchingBank = isFetchingBank,
                    lastBankUpdate = lastBankUpdate,
                    onRefreshBank = { viewModel.fetchBankRates() },
                    ziraatRates = ziraatRates,
                    isFetchingZiraat = isFetchingZiraat,
                    lastZiraatUpdate = lastZiraatUpdate,
                    onRefreshZiraat = { viewModel.fetchZiraatRates() },
                    selectedTickerKeys = homeTickerAssetKeys,
                    isTickerCustomized = isHomeTickerCustomized,
                    onToggleTickerAsset = { key ->
                        val msg = viewModel.toggleHomeTickerAsset(key)
                        if (msg != null) {
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onResetTickerAssets = {
                        viewModel.resetHomeTickerAssets()
                        Toast.makeText(context, "Anasayfa piyasa bandı varsayılana sıfırlandı", Toast.LENGTH_SHORT).show()
                    },
                    scheduleConfig = marketScheduleConfig,
                    priceAlarms = marketPriceAlarms,
                    onUpdateSchedule = { viewModel.updateMarketScheduleConfig(it) },
                    onSaveAlarm = { viewModel.addOrUpdateMarketAlarm(it) },
                    onToggleAlarm = { id, enabled -> viewModel.toggleMarketAlarm(id, enabled) },
                    onDeleteAlarm = { id -> viewModel.deleteMarketAlarm(id) },
                    onSendTestSummary = { cb -> viewModel.sendTestMarketSummary(cb) },
                    onDismiss = { showMarketSheet = false }
                )
            }
        } else if (selectedTab == 1) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                MovementsScreen(
                    selectedSubTab = movementsSubTab,
                    onSelectSubTab = { movementsSubTab = it },
                    isDark = isDark,
                    transactions = uiState.transactions,
                    onTogglePaid = { tx, isPaid -> viewModel.toggleTransactionPaid(tx, isPaid) },
                    onAddExpense = {
                        editingTransactionId = null
                        editingTransactionFallback = null
                        initialSavingCategory = null
                        initialQuickAmount = null
                        initialQuickPerson = null
                        initialQuickType = TransactionType.EXPENSE
                        showAddDialog = true
                    },
                    onEditExpense = { tx ->
                        editingTransactionId = tx.id
                        editingTransactionFallback = tx
                        initialSavingCategory = null
                        initialQuickAmount = null
                        initialQuickPerson = null
                        showAddDialog = true
                    },
                    onDeleteExpense = { tx -> viewModel.deleteTransaction(tx.id) },
                    monthlyRules = monthlyPaymentRules,
                    expenseCategories = expenseCategories,
                    persons = persons,
                    remindMissingEnabled = remindMissingMonthlyPayments,
                    onQuickEnterMissing = { item ->
                        editingTransactionId = null
                        editingTransactionFallback = null
                        initialQuickType = TransactionType.EXPENSE
                        initialSavingCategory = item.categoryName
                        initialQuickAmount = item.suggestedAmount
                        initialQuickPerson = item.suggestedPerson
                        showAddDialog = true
                    },
                    onToggleMasterMissingNotif = { enabled ->
                        viewModel.setRemindMissingMonthlyPayments(enabled)
                    },
                    onToggleMonthlyRule = { cat, enabled, amt, person ->
                        viewModel.toggleMonthlyPaymentRule(cat, enabled, amt, person)
                    },
                    onSaveMonthlyRule = { rule -> viewModel.saveMonthlyPaymentRule(rule) },
                    onDeleteMonthlyRule = { ruleId -> viewModel.deleteMonthlyPaymentRule(ruleId) },
                    onSkipMonthlyForMonth = { cat, skip ->
                        viewModel.skipMonthlyPaymentForCurrentMonth(cat, skip)
                        if (skip) {
                            Toast.makeText(context, "\"$cat\" sadece bu ay için atlandı", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onSendTestMissingNotif = { cb ->
                        viewModel.sendTestMissingPaymentNotification(cb)
                    },
                    onAddIncome = {
                        editingTransactionId = null
                        editingTransactionFallback = null
                        initialQuickType = TransactionType.INCOME
                        showAddDialog = true
                    },
                    onEditIncome = { tx ->
                        editingTransactionId = tx.id
                        editingTransactionFallback = tx
                        showAddDialog = true
                    },
                    onDeleteIncome = { tx -> viewModel.deleteTransaction(tx.id) },
                    onRepeatIncome = { tx ->
                        val repeated = tx.copy(
                            id = 0,
                            timestamp = System.currentTimeMillis(),
                            isPaid = true,
                            installments = 1
                        )
                        viewModel.addTransactionWithInstallments(repeated, repeatUntilYearEnd = false)
                        Toast.makeText(context, "\"${tx.title}\" bugüne tekrarlandı", Toast.LENGTH_SHORT).show()
                    },
                    onEditHistoryTx = { tx ->
                        editingTransactionId = tx.id
                        editingTransactionFallback = tx
                        showAddDialog = true
                    },
                    onDeleteHistoryTx = { tx -> viewModel.deleteTransaction(tx.id) },
                    onRepeatHistoryTx = { tx ->
                        val repeated = tx.copy(
                            id = 0,
                            timestamp = System.currentTimeMillis(),
                            isPaid = tx.type != TransactionType.EXPENSE,
                            installments = 1
                        )
                        viewModel.addTransactionWithInstallments(repeated, repeatUntilYearEnd = false)
                        Toast.makeText(context, "\"${tx.title}\" bugüne tekrarlandı", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        } else if (selectedTab == 2) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                SavingsScreen(
                    transactions = uiState.transactions,
                    goldPrices = goldPrices,
                    bankRates = bankRates,
                    onAddSaving = { cat ->
                        editingTransactionId = null
                        editingTransactionFallback = null
                        initialSavingCategory = cat
                        showAddDialog = true
                    },
                    onDeleteSavingTransaction = { viewModel.deleteTransaction(it) },
                    preferenceManager = viewModel.preferenceManager,
                    customPricesTrigger = customPricesTrigger,
                    onUpdateCustomPrice = { category, price ->
                        viewModel.updateCustomPrice(category, price)
                    },
                    ziraatRates = ziraatRates,
                    besPortfolios = uiState.besPortfolios,
                    onUpdateBes = { viewModel.updateBesPortfolio(it) },
                    onDeleteBes = { viewModel.deleteBesPortfolio(it) }
                )
            }
        } else if (selectedTab == 3) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnalyticsScreen(
                    transactions = uiState.transactions,
                    goldPrices = goldPrices,
                    bankRates = bankRates,
                    preferenceManager = viewModel.preferenceManager,
                    ziraatRates = ziraatRates,
                    besPortfolios = uiState.besPortfolios,
                    expenseCategories = expenseCategories,
                    categoryBudgetLimits = categoryBudgetLimits,
                    onSaveBudgetLimit = { cat, limit ->
                        viewModel.setCategoryBudgetLimit(cat, limit)
                    },
                    monthlyPaymentRules = monthlyPaymentRules
                )
            }
        } else if (selectedTab == 4) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                SettingsScreen(viewModel)
            }
        } else if (selectedTab == 5) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                SavingsCalculatorScreen()
            }
        } else if (selectedTab == 6) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                MortgageCalculatorScreen()
            }
        }
    }

    if (showProfileMenu) {
        val authUser = authState as? com.example.viewmodel.AuthState.Authenticated
        val profileDisplayName = authUser?.userName?.takeIf { it.isNotBlank() }
            ?: savedName.takeIf { it != "Gizli Kullanici" && it.isNotBlank() }
            ?: "Aile Bütçesi"
        val profileSubtitle = authUser?.userEmail?.takeIf { it.isNotBlank() }
            ?: currentUserId.takeIf { it.isNotBlank() && it != "offline_user" }
            ?: "Çevrimdışı Çalışma Alanı"
        val profilePhoto = authUser?.profilePictureUrl ?: savedPicUrl.takeIf { it.isNotBlank() }
        val isSignedIn = authUser != null || currentUserId.isNotBlank()
        val isOnlineAccount = authUser != null || (currentUserId.isNotBlank() && currentUserId != "offline_user")

        ProfileMenuBottomSheet(
            displayName = profileDisplayName,
            accountSubtitle = profileSubtitle,
            profilePictureUrl = profilePhoto,
            isSignedIn = isSignedIn,
            isCloudAuthenticated = isOnlineAccount,
            lastCloudSyncAt = lastCloudSyncAt,
            isSyncingCloud = isSyncingCloud,
            lastCloudSyncError = lastCloudSyncError,
            isDarkTheme = isDark,
            isTestChannel = viewModel.preferenceManager.useTestUpdateChannel,
            onToggleTheme = { viewModel.toggleDarkTheme(it) },
            onSyncCloudNow = {
                val activityContext = context.findActivity() ?: context
                viewModel.syncToCloudNow(
                    beforeBackup = { authViewModel?.ensureFirebaseSessionSilently(activityContext) }
                ) { ok, msg ->
                    Toast.makeText(
                        context,
                        msg,
                        if (ok) Toast.LENGTH_SHORT else Toast.LENGTH_LONG
                    ).show()
                }
            },
            onCheckUpdate = {
                showProfileMenu = false
                updateDialogState = UpdateDialogState.Checking
                coroutineScope.launch {
                    val info = appUpdater.checkForUpdate()
                    updateDialogState = if (info != null) {
                        UpdateDialogState.Available(info)
                    } else {
                        UpdateDialogState.UpToDate(
                            currentVersion = BuildConfig.VERSION_NAME,
                            isTestChannel = appUpdater.isTestChannelEnabled()
                        )
                    }
                }
            },
            onShareApp = {
                AppUpdater.shareLatestAppLink(context)
            },
            onOpenSavingsCalculator = {
                if (selectedTab <= 3) previousMainTab = selectedTab
                selectedTab = 5
                showProfileMenu = false
            },
            onOpenMortgageCalculator = {
                if (selectedTab <= 3) previousMainTab = selectedTab
                selectedTab = 6
                showProfileMenu = false
            },
            onOpenSettings = {
                if (selectedTab <= 3) previousMainTab = selectedTab
                selectedTab = 4
                showProfileMenu = false
            },
            onAuthAction = {
                showProfileMenu = false
                onSignOut()
            },
            onDismiss = { showProfileMenu = false }
        )
    }

    updateDialogState?.let { dialogState ->
        val isMandatory = (dialogState as? UpdateDialogState.Available)?.info?.isMandatory == true
        AppUpdateDialog(
            state = dialogState,
            onInstall = { info ->
                appUpdater.downloadAndInstallUpdate(info)
            },
            onDismiss = {
                if (!isMandatory) {
                    updateDialogState = null
                }
            }
        )
    }

    if (showAddDialog) {
        val fixedType = when (selectedTab) {
            1 -> when (movementsSubTab) {
                0 -> TransactionType.EXPENSE
                1 -> TransactionType.INCOME
                else -> initialQuickType
            }
            2 -> TransactionType.SAVING
            else -> initialQuickType
        }
        
        AddTransactionDialog(
            incomeCategories = viewModel.incomeCategories.collectAsStateWithLifecycle().value,
            expenseCategories = expenseCategories,
            savingCategories = viewModel.savingCategories.collectAsStateWithLifecycle().value,
            persons = persons,
            fixedType = fixedType,
            editingTransaction = editingTransaction,
            initialCategoryName = initialSavingCategory,
            initialAmount = initialQuickAmount,
            initialPersonName = initialQuickPerson,
            onDismiss = {
                showAddDialog = false
                initialSavingCategory = null
                initialQuickType = null
                initialQuickAmount = null
                initialQuickPerson = null
                editingTransactionId = null
                editingTransactionFallback = null
            },
            onSave = { id, amount, title, type, category, person, timestamp, q, up, inst, isPaid, repeatUntilYearEnd ->
                val newTx = Transaction(
                    id = id,
                    amount = amount,
                    title = title,
                    type = type,
                    category = category,
                    person = person,
                    timestamp = timestamp,
                    quantity = q,
                    unitPrice = up,
                    installments = inst,
                    isPaid = isPaid
                )
                viewModel.addTransactionWithInstallments(newTx, repeatUntilYearEnd)
                showAddDialog = false
                initialSavingCategory = null
                initialQuickType = null
                initialQuickAmount = null
                initialQuickPerson = null
                editingTransactionId = null
                editingTransactionFallback = null
            }
        )
    }

    if (showAddGoalDialog) {
        AddSavingDialog(
            onDismiss = { showAddGoalDialog = false },
            onSave = { title, target, saved ->
                viewModel.addSaving(
                    com.example.data.SavingGoal(
                        title = title,
                        targetAmount = target,
                        savedAmount = saved
                    )
                )
                showAddGoalDialog = false
            }
        )
    }
}
