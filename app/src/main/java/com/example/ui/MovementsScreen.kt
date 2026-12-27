package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppCategory
import com.example.data.MonthlyExpectedPaymentRule
import com.example.data.MonthlyRuleChecklistItem
import com.example.data.Person
import com.example.data.Transaction
import com.example.data.TransactionType
import com.example.ui.theme.CyberBorderStroke
import com.example.ui.theme.CyberNeonCoral
import java.util.Calendar

/**
 * Unified "Hareketler" hub combining Ödemeler, Gelirler, and Tüm Geçmiş
 * under a clean top 3-segment switcher so the bottom bar stays spacious (4 tabs)
 * and every money movement is easy to find in one place.
 */
@Composable
fun MovementsScreen(
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    isDark: Boolean,
    transactions: List<Transaction>,
    onTogglePaid: (Transaction, Boolean) -> Unit,
    onAddExpense: () -> Unit,
    onEditExpense: (Transaction) -> Unit,
    onDeleteExpense: (Transaction) -> Unit,
    monthlyRules: List<MonthlyExpectedPaymentRule>,
    expenseCategories: List<AppCategory>,
    persons: List<Person>,
    remindMissingEnabled: Boolean,
    onQuickEnterMissing: (MonthlyRuleChecklistItem) -> Unit,
    onToggleMasterMissingNotif: (Boolean) -> Unit,
    onToggleMonthlyRule: (String, Boolean, Double?, String?) -> Unit,
    onSaveMonthlyRule: (MonthlyExpectedPaymentRule) -> Unit,
    onDeleteMonthlyRule: (String) -> Unit,
    onSkipMonthlyForMonth: (String, Boolean) -> Unit,
    onSendTestMissingNotif: ((Boolean, String) -> Unit) -> Unit,
    onAddIncome: () -> Unit,
    onEditIncome: (Transaction) -> Unit,
    onDeleteIncome: (Transaction) -> Unit,
    onRepeatIncome: (Transaction) -> Unit,
    onEditHistoryTx: (Transaction) -> Unit,
    onDeleteHistoryTx: (Transaction) -> Unit,
    onRepeatHistoryTx: (Transaction) -> Unit
) {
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

    val pendingBillsCount = remember(transactions, currentMonthEnd) {
        transactions.count {
            it.type == TransactionType.EXPENSE && !it.isPaid && it.timestamp < currentMonthEnd
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MovementsSegmentedTopBar(
            selectedTab = selectedSubTab,
            pendingBillsCount = pendingBillsCount,
            onSelectTab = onSelectSubTab,
            modifier = Modifier
                .widthIn(max = 600.dp)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedSubTab) {
                0 -> PaymentsScreen(
                    transactions = transactions,
                    onTogglePaid = onTogglePaid,
                    onAddExpense = onAddExpense,
                    onEditExpense = onEditExpense,
                    onDeleteExpense = onDeleteExpense,
                    monthlyRules = monthlyRules,
                    expenseCategories = expenseCategories,
                    persons = persons,
                    remindMissingEnabled = remindMissingEnabled,
                    onQuickEnterMissing = onQuickEnterMissing,
                    onToggleMasterMissingNotif = onToggleMasterMissingNotif,
                    onToggleMonthlyRule = onToggleMonthlyRule,
                    onSaveMonthlyRule = onSaveMonthlyRule,
                    onDeleteMonthlyRule = onDeleteMonthlyRule,
                    onSkipMonthlyForMonth = onSkipMonthlyForMonth,
                    onSendTestMissingNotif = onSendTestMissingNotif
                )

                1 -> IncomesScreen(
                    transactions = transactions,
                    onAddIncome = onAddIncome,
                    onEditIncome = onEditIncome,
                    onDeleteIncome = onDeleteIncome,
                    onRepeatIncome = onRepeatIncome
                )

                else -> HistoryScreen(
                    isDark = isDark,
                    transactions = transactions,
                    onEdit = onEditHistoryTx,
                    onDelete = onDeleteHistoryTx,
                    onTogglePaid = onTogglePaid,
                    onRepeat = onRepeatHistoryTx
                )
            }
        }
    }
}

@Composable
private fun MovementsSegmentedTopBar(
    selectedTab: Int,
    pendingBillsCount: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val borderColor = if (isDark) CyberBorderStroke else Color(0xFFD8E1EC)
    val containerBg = if (isDark) Color(0xFF141C2B) else Color.White
    val coral = if (isDark) CyberNeonCoral else Color(0xFFE11D48)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        color = containerBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 1.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val tabs = listOf(
                Triple(0, "Ödemeler", Icons.Rounded.CreditCard),
                Triple(1, "Gelirler", Icons.AutoMirrored.Rounded.TrendingUp),
                Triple(2, "Geçmiş", Icons.Rounded.History)
            )
            tabs.forEach { (index, title, icon) ->
                val isSelected = selectedTab == index
                val activeBg = if (isDark) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primary
                val contentColor = when {
                    isSelected && isDark -> MaterialTheme.colorScheme.primary
                    isSelected -> MaterialTheme.colorScheme.onPrimary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    onClick = { onSelectTab(index) },
                    shape = RoundedCornerShape(11.dp),
                    color = if (isSelected) activeBg else Color.Transparent,
                    border = if (isSelected && isDark) BorderStroke(0.7.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) else null,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .testTag("movements_tab_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = contentColor
                        )
                        if (index == 0 && pendingBillsCount > 0) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected && !isDark) Color.White.copy(alpha = 0.25f) else coral.copy(alpha = if (isDark) 0.22f else 0.14f)
                            ) {
                                Text(
                                    text = pendingBillsCount.toString(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSelected && !isDark) Color.White else coral,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
